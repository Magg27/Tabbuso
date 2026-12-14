import hashlib,json,os,re,shutil,subprocess,sys,zipfile
from pathlib import Path
work,repo=map(Path,sys.argv[1:]); source=Path(__file__).resolve().parent
root=work/'projects'; root.mkdir()
targets=['1.21.6', '1.21.7', '1.21.8', '1.21.9', '1.21.10']

def prepare(v,kind):
    dest=root/v/kind; dest.mkdir(parents=True)
    for name in ('gradle','gradlew','LICENSE'):
        p=repo/name
        if p.is_dir(): shutil.copytree(p,dest/name)
        elif p.is_file(): shutil.copy2(p,dest/name)
    for name in ('build.gradle','settings.gradle','gradle.properties'):
        shutil.copy2(repo/name if kind=='tabbuso' else source/('benchmark-'+name),dest/name)
    prop=dest/'gradle.properties'; text=prop.read_text()
    for key,value in [('minecraft_version',v),('mod_version','1.3.0-test.10' if kind=='tabbuso' else '2.1.0-test.8')]:
        text,n=re.subn(r'^'+key+r'=.*$',key+'='+value,text,flags=re.M); assert n==1,key
    prop.write_text(text)
    if kind=='tabbuso':
        p=dest/'build.gradle'; text,n=re.subn(r'^\s*modCompileOnly\([^\n]*modmenu[^\n]*\n','\n',p.read_text(),flags=re.M); assert n==1; p.write_text(text)
    shutil.copytree(source/v/kind/'src',dest/'src')
    ns='v'+v.replace('.','_'); java=dest/'src/main/java'; res=dest/'src/main/resources'
    def relocate(text):
        return re.sub(r'au\.magg\.tabbuso(?:\.mixin(?=\.|\s*;|\s*"))?',lambda m:'au.magg.tabbuso.'+('mixin.'+ns if m.group().endswith('.mixin') else ns),text)
    for f in java.rglob('*.java'): f.write_text(relocate(f.read_text()))
    if kind=='tabbuso':
        p=res/'tabbuso.mixins.json'; cfg=json.loads(p.read_text()); cfg['package']='au.magg.tabbuso.mixin.'+ns; p.write_text(json.dumps(cfg,indent=2)+'\n')
        p=res/'fabric.mod.json'; m=json.loads(p.read_text()); m['entrypoints']['client']=['au.magg.tabbuso.'+ns+'.TabbusoClient']; p.write_text(json.dumps(m,indent=2)+'\n')
    return dest
import concurrent.futures, signal, threading, time

cancel=threading.Event()
print_lock=threading.Lock()

def emit(*args):
    with print_lock: print(*args,flush=True)

def available_mib():
    return int(re.search(r'^MemAvailable:\s+(\d+)',Path('/proc/meminfo').read_text(),re.M)[1])//1024

cpu=len(os.sched_getaffinity(0))
reserve=int(os.environ.get('TABBUSO_BUILD_RESERVE_MIB','6144'))
budget=int(os.environ.get('TABBUSO_BUILD_CLIENT_MIB','6144'))
requested=os.environ.get('TABBUSO_BUILD_JOBS','auto')
if reserve<2048 or budget<4096: raise SystemExit('Build reserve must be >=2048 MiB and per-build budget >=4096 MiB')
mem_slots=(available_mib()-reserve)//budget
if mem_slots<1: raise SystemExit('Insufficient available RAM for a build; close other applications or adjust build memory budget')
ceiling=min(len(targets),max(1,cpu//3),mem_slots,4)
if requested!='auto':
    n=int(requested)
    if not 1<=n<=4: raise SystemExit('TABBUSO_BUILD_JOBS must be auto or 1–4')
    ceiling=min(ceiling,n)
workers=min(4,max(1,cpu//ceiling))
def valid_jar(jar,v,kind):
    try:
        with zipfile.ZipFile(jar) as z:
            m=json.loads(z.read('fabric.mod.json'))
            return m['id']==('tabbuso' if kind=='tabbuso' else 'tablistbenchmark') and m['version']==('1.3.0-test.10' if kind=='tabbuso' else '2.1.0-test.8') and m['depends']['minecraft']=='='+v and z.testzip() is None
    except (OSError,ValueError,KeyError,zipfile.BadZipFile): return False

def gradle(src,log,v,kind):
    cmd=['bash','./gradlew','--no-daemon','--console=plain',f'--max-workers={workers}','-Dorg.gradle.jvmargs=-Xmx3G -Dfile.encoding=UTF-8','remapJar']
    if os.environ.get('TABBUSO_BUILD_OFFLINE')=='1': cmd.insert(2,'--offline')
    start=time.monotonic(); last=start; offset=0; latest='Gradle starting'
    with log.open('w') as f:
        proc=subprocess.Popen(cmd,cwd=src,stdout=f,stderr=subprocess.STDOUT,start_new_session=True)
        try:
            while proc.poll() is None:
                if cancel.wait(1): raise InterruptedError('Build cancelled')
                now=time.monotonic()
                if now-start>900: raise subprocess.TimeoutExpired(cmd,900)
                with log.open(errors='replace') as r:
                    r.seek(offset); chunk=r.read(); offset=r.tell()
                for line in chunk.splitlines():
                    if line.strip(): latest=line.strip()[:220]
                    if line.startswith('> Task ') or 'lock' in line.lower() or 'Downloading ' in line: emit(f'{v} {kind} | {line.strip()[:220]}')
                if now-last>=15:
                    emit(f'{v} {kind} | {now-start:.0f}s | {latest} | free RAM {available_mib()} MiB'); last=now
            return proc.returncode
        finally:
            if proc.poll() is None:
                try: os.killpg(proc.pid,signal.SIGTERM)
                except ProcessLookupError: pass
                try: proc.wait(timeout=10)
                except subprocess.TimeoutExpired:
                    try: os.killpg(proc.pid,signal.SIGKILL)
                    except ProcessLookupError: pass
                    proc.wait()

def build_version(v):
    folder=work/v; folder.mkdir()
    for kind in ('tabbuso','benchmark'):
        if cancel.is_set(): return
        log=folder/(kind+'-compile.txt'); src=None; failed=True
        try:
            src=prepare(v,kind)
            if True:
                emit(v,kind,'compiling against official mappings')
                rc=gradle(src,log,v,kind)
                if rc: raise RuntimeError('Gradle exit '+str(rc))
                if 'Cannot remap ' in log.read_text(errors='replace'): raise RuntimeError('Unresolved Mixin remapping warning; candidate blocked before launch')
                good=[jar for jar in (src/'build/libs').glob('*.jar') if not jar.name.endswith(('-dev.jar','-sources.jar','-javadoc.jar')) and valid_jar(jar,v,kind)]
                assert len(good)==1,good
                shutil.copy2(good[0],folder/(kind+'.jar')); emit(v,kind,'COMPILE PASS')
            failed=False
        except Exception as exc:
            with log.open('a') as f: f.write('\n'+repr(exc)+'\n')
            emit(v,kind,'BLOCKED:',exc)
        finally:
            if src is not None:
                shutil.copytree(src/'src',folder/(kind+'-source'))
                if failed: emit(v,kind,'see',log)

pool=concurrent.futures.ThreadPoolExecutor(max_workers=ceiling)
try:
    remaining=iter(reversed(targets)); pending=set(); exhausted=False
    while pending or not exhausted:
        if not exhausted and len(pending)<ceiling and available_mib()>=reserve+budget:
            try: v=next(remaining)
            except StopIteration: exhausted=True
            else: pending.add(pool.submit(build_version,v)); time.sleep(1); continue
        if not pending:
            if not exhausted: raise SystemExit('Insufficient available RAM for remaining builds; completed candidates preserved')
            break
        done,pending=concurrent.futures.wait(pending,timeout=2,return_when=concurrent.futures.FIRST_COMPLETED)
        for f in done: f.result()
except KeyboardInterrupt:
    emit('Interrupt received; stopping active Gradle builds and retaining completed candidates')
    cancel.set()
    raise SystemExit(130)
finally:
    cancel.set(); pool.shutdown(wait=True,cancel_futures=True)
emit('Compiled pairs:',[v for v in targets if all((work/v/(k+'.jar')).is_file() for k in ('tabbuso','benchmark'))])

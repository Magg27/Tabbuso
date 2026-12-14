import hashlib,json,os,re,shutil,subprocess,sys,zipfile
from pathlib import Path
work,repo,prism=map(Path,sys.argv[1:4]); root=work/'projects'; root.mkdir(exist_ok=True)
payload=Path(__file__).resolve().parent
spec=json.loads((payload/'versions.json').read_text()); targets=list(spec)
with_benchmarks='--with-benchmarks' in sys.argv[4:]
kinds=('tabbuso','benchmark') if with_benchmarks else ('tabbuso',)

def version_for(v,kind): return spec[v][kind]

def prepare(v,kind):
    src=root/v/kind; src.mkdir(parents=True)
    for name in ('gradle','gradlew','LICENSE','LICENSE.txt'):
        p=repo/name
        if p.is_dir(): shutil.copytree(p,src/name)
        elif p.is_file(): shutil.copy2(p,src/name)
    for name in ('build.gradle','gradle.properties','settings.gradle'):
        shutil.copy2(repo/name if kind=='tabbuso' else payload.parent/('benchmark-'+name),src/name)
    prop=src/'gradle.properties'; text=prop.read_text()
    for key,value in [('minecraft_version',v),('mod_version',version_for(v,kind))]:
        text,n=re.subn(r'^'+key+r'=.*$',key+'='+value,text,flags=re.M); assert n==1,key
    prop.write_text(text)
    f=src/'build.gradle'; text=f.read_text()
    if kind=='tabbuso':
        text,n=re.subn(r'^\s*modCompileOnly\([^\n]*modmenu[^\n]*\n','\n',text,flags=re.M); assert n==1
    if v in ('1.14','1.14.1','1.14.2','1.14.3'):
        mapping=work/'mappings'/(v+'.jar')
        if not mapping.is_file(): raise RuntimeError('No composed mappings for '+v)
        text,n=re.subn(r'mappings\s+loom\.officialMojangMappings\(\)',lambda _: 'mappings files('+json.dumps(str(mapping.resolve()))+')',text)
        assert n==1, 'Expected Mojang mappings declaration'
    j=spec[v]['java']; assert 'JavaLanguageVersion.of(21)' in text; text,n=re.subn(r'(options\.release\s*=\s*)21',rf'\g<1>{j}',text); assert n==1; f.write_text(text)
    shutil.copytree(payload/v/'tabbuso/src' if kind=='tabbuso' else payload.parent/'benchmarks'/v/'src',src/'src')
    return src

def inventory(src,v,out):
    cache=Path(os.environ.get('GRADLE_USER_HOME',str(Path.home()/'.gradle')))/'caches/fabric-loom'
    roots=[src/'.gradle/loom-cache',cache/'minecraftMaven',cache/v]
    jars=[]
    for r in roots:
        if r.is_dir():
            for p in r.rglob('*.jar'):
                if not any((part==v or part.startswith(v+'-')) for part in p.parts) or p.name.endswith(('-sources.jar','-javadoc.jar')): continue
                try:
                    with zipfile.ZipFile(p) as z:
                        if 'net/minecraft/client/gui/Gui.class' in z.namelist(): jars.append(p)
                except (OSError,zipfile.BadZipFile): pass
    jars=list(dict.fromkeys(jars))
    if not jars:
        out.write_text('No Mojang-named cached client JAR located.\n'); return
    classes=set()
    for p in (src/'src/main/java').rglob('*.java'):
        classes.update(re.findall(r'^import ((?:net\.minecraft|com\.mojang\.blaze3d)\.[\w.]+);',p.read_text(),re.M))
    classes.update(('net.minecraft.client.gui.Font','net.minecraft.client.gui.screens.Screen','net.minecraft.client.gui.screens.ChatScreen','net.minecraft.client.gui.components.events.GuiEventListener','net.minecraft.client.resources.PlayerSkin','net.minecraft.world.entity.player.PlayerSkin','com.mojang.blaze3d.systems.GpuDevice','net.minecraft.client.gui.Gui','net.minecraft.client.gui.render.GuiRenderer','net.minecraft.client.gui.components.PlayerTabOverlay','net.minecraft.client.gui.screens.worldselection.WorldOpenFlows','net.minecraft.client.multiplayer.PlayerInfo','com.mojang.blaze3d.textures.GpuTexture','net.minecraft.util.thread.BlockableEventLoop','net.minecraft.util.thread.ReentrantBlockableEventLoop','com.mojang.blaze3d.systems.RenderSystem'))
    with out.open('w') as f:
        f.write('Named classpath: '+os.pathsep.join(map(str,jars))+'\n'); f.flush()
        subprocess.run(['javap','-p','-s','-classpath',os.pathsep.join(map(str,jars)),*sorted(classes)],stdout=f,stderr=subprocess.STDOUT,timeout=90)
        for c in ('net.minecraft.client.gui.render.GuiRenderer','net.minecraft.client.gui.Gui','net.minecraft.client.gui.GuiGraphics'):
            subprocess.run(['javap','-p','-c','-classpath',os.pathsep.join(map(str,jars)),c],stdout=f,stderr=subprocess.STDOUT,timeout=90)

import concurrent.futures, signal, threading, time

cancel=threading.Event()
print_lock=threading.Lock()

def emit(*args):
    with print_lock: print(*args,flush=True)

def available_mib():
    return int(re.search(r'^MemAvailable:\s+(\d+)',Path('/proc/meminfo').read_text(),re.M)[1])//1024

if all((work/v/(k+'.jar')).is_file() for v in targets for k in kinds):
    (work/'compiled-hashes.json').write_text(json.dumps({v:{k:hashlib.sha256((work/v/(k+'.jar')).read_bytes()).hexdigest() for k in kinds} for v in targets},indent=2)+'\n')
    print('All candidates recovered; no Gradle compilation needed',flush=True)
    sys.exit(0)
if any(not (work/v/(k+'.jar')).is_file() for v in ('1.14','1.14.1','1.14.2','1.14.3') for k in kinds):
    subprocess.run([sys.executable,str(payload/'compose-mappings.py'),str(work/'mappings')],check=True)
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
emit(f'Parallel build plan: {ceiling} version workers, {workers} Gradle workers each, available RAM={available_mib()} MiB, reserve={reserve} MiB, budget={budget} MiB/build')


def valid_jar(jar,v,kind):
    try:
        with zipfile.ZipFile(jar) as z:
            m=json.loads(z.read('fabric.mod.json'))
            return m['id']==('tabbuso' if kind=='tabbuso' else 'tablistbenchmark') and m['version']==version_for(v,kind) and m['depends']['minecraft']=='='+v and z.testzip() is None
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
    folder=work/v; folder.mkdir(exist_ok=True)
    for kind in kinds:
        if cancel.is_set(): return
        if valid_jar(folder/(kind+'.jar'),v,kind):
            source=payload/v/'tabbuso/src' if kind=='tabbuso' else payload.parent/'benchmarks'/v/'src'
            if not (folder/(kind+'-source')).exists(): shutil.copytree(source,folder/(kind+'-source'))
            emit(v,kind,'reusing verified cached candidate')
            continue
        log=folder/(kind+'-compile.txt'); src=None; failed=True
        try:
            src=prepare(v,kind)
            if True:
                emit(v,kind,'compiling against '+('composed intermediary mappings' if v in ('1.14','1.14.1','1.14.2','1.14.3') else 'official mappings'))
                rc=gradle(src,log,v,kind)
                if rc: raise RuntimeError('Gradle exit '+str(rc))
                if 'Cannot remap ' in log.read_text(errors='replace'): raise RuntimeError('Unresolved Mixin remapping warning; candidate blocked before launch')
                good=[jar for jar in (src/'build/libs').glob('*.jar') if not jar.name.endswith(('-dev.jar','-sources.jar','-javadoc.jar')) and valid_jar(jar,v,kind)]
                assert len(good)==1,good
                with zipfile.ZipFile(good[0]) as z:
                    prefix='au/magg/tabbuso/' if kind=='tabbuso' else 'au/magg/tabbench/'
                    majors={int.from_bytes(z.read(n)[6:8],'big') for n in z.namelist() if n.startswith(prefix) and n.endswith('.class')}
                    assert majors=={spec[v]['java']+44}, f'Unexpected classfile versions: {majors}'
                shutil.copy2(good[0],folder/(kind+'.jar')); emit(v,kind,'COMPILE PASS; Java 8 classfiles verified')
            failed=False
        except Exception as exc:
            with log.open('a') as f: f.write('\n'+repr(exc)+'\n')
            emit(v,kind,'BLOCKED:',exc)
        finally:
            if src is not None:
                shutil.copytree(src/'src',folder/(kind+'-source'))
                if failed and not cancel.is_set():
                    try: inventory(src,v,folder/(kind+'-api.txt'))
                    except Exception as exc: (folder/(kind+'-api-error.txt')).write_text(repr(exc))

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
compiled={v:{k:hashlib.sha256((work/v/(k+'.jar')).read_bytes()).hexdigest() for k in kinds if (work/v/(k+'.jar')).is_file()} for v in targets}
(work/'compiled-hashes.json').write_text(json.dumps(compiled,indent=2)+'\n')
emit('Compiled renderers:',[v for v in targets if len(compiled[v])==len(kinds)])
if not all(len(compiled[v])==len(kinds) for v in targets): raise SystemExit('No complete legacy builds')

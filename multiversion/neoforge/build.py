import argparse, concurrent.futures, difflib, hashlib, json, os, re, shutil, signal, subprocess, sys, tempfile, zipfile
from pathlib import Path

HERE=Path(__file__).resolve().parent
sys.path.insert(0,str(HERE.parent))
from resource_scheduler import Scheduler
ROOT=HERE.parents[1]
SPEC=json.loads((HERE/'checkpoint.json').read_text())
VERSION='1.3.0'
PREFIX='au/magg/tabbuso/neo/'
SHARED=['TabDecorationClock','TabLayout','TabOpenState','TabProfile']

def need(ok,message):
    if not ok: raise RuntimeError(message)

def digest(b): return hashlib.sha256(b).hexdigest()
def sha(p): return digest(p.read_bytes())
def entries(p):
    with zipfile.ZipFile(p) as z:
        ns=[n for n in z.namelist() if not n.endswith('/')]
        need(len(ns)==len(set(ns)) and z.testzip() is None,'Invalid JAR '+str(p))
        return {n:z.read(n) for n in ns}

def pack(p,data):
    p.parent.mkdir(parents=True,exist_ok=True)
    tmp=p.with_suffix('.tmp')
    with zipfile.ZipFile(tmp,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as z:
        for n,b in sorted(data.items()):
            i=zipfile.ZipInfo(n,(1980,1,1,0,0,0)); i.compress_type=zipfile.ZIP_DEFLATED;z.writestr(i,b,compresslevel=9)
    need(entries(tmp)==data,'ZIP roundtrip failed');os.replace(tmp,p)

def add(data,n,b):
    need(n not in data,'Duplicate '+n);data[n]=b

def command(args,log,cwd=None,env=None,timeout=1200):
    log.parent.mkdir(parents=True,exist_ok=True)
    with log.open('w') as f:
        p=subprocess.Popen(list(map(str,args)),cwd=cwd,env=env,stdout=f,stderr=subprocess.STDOUT,start_new_session=True)
        try:
            rc=p.wait(timeout=timeout);need(rc==0,'Command failed: '+str(log))
        finally:
            if p.poll() is None:
                os.killpg(p.pid,signal.SIGTERM)
                try:p.wait(10)
                except subprocess.TimeoutExpired:os.killpg(p.pid,signal.SIGKILL);p.wait()

def available():
    return int(re.search(r'^MemAvailable:\s+(\d+)',Path('/proc/meminfo').read_text(),re.M)[1])//1024

def build(a):
    need(re.match(r'javac 25(?:[.\s]|$)',subprocess.check_output([str(a.jdk/'bin/javac'),'-version'],stderr=subprocess.STDOUT,text=True)),'JDK 25 required')
    need(sha(a.base)==SPEC['base_sha256'],'Rebuilt Fabric checkpoint hash differs')
    versions=SPEC['versions'];need(len(versions)==23 and versions[0]=='1.20.2' and versions[-1]=='26.4','Unexpected NeoForge matrix')
    work=Path(tempfile.mkdtemp(prefix='neo-source-',dir=a.output.parent.parent));logs=work/'logs'; logs.mkdir();print('NeoForge build work:',work,flush=True)
    scheduler=Scheduler('neoforge-build','build','TABBUSO_NEO_BUILD_JOBS');cpus=scheduler.cpus;workers=scheduler.workers
    java17=Path(os.environ.get('TABBUSO_JAVA17','/usr/lib/jvm/java-17-openjdk'));java21=Path(os.environ.get('TABBUSO_JAVA21','/usr/lib/jvm/java-21-openjdk'))
    for j in (java17,java21,a.jdk):need((j/'bin/java').is_file(),'Missing Java runtime '+str(j))
    print(f'Building {len(versions)} NeoForge ports: up to {scheduler.cap} parallel projects, {workers} workers each, {cpus} CPUs',flush=True)
    cache=Path(os.environ.get('TABBUSO_NEO_COMPILED_CACHE',str(Path.home()/'.cache/tabbuso/neoforge-source-compiled')))
    cache.mkdir(parents=True,exist_ok=True)
    compiler=subprocess.check_output([str(a.jdk/'bin/javac'),'-version'],stderr=subprocess.STDOUT)
    def compile_port(v):
        source=HERE/'ports'/v
        key=hashlib.sha256(compiler+b''.join(str(f.relative_to(source)).encode()+b'\0'+hashlib.sha256(f.read_bytes()).digest() for f in sorted(source.rglob('*')) if f.is_file())).hexdigest()
        cached=cache/(key+'.jar')
        if cached.is_file() and os.environ.get('TABBUSO_SOURCE_FORCE')!='1':
            try:
                data=entries(cached)
                if {n:digest(b) for n,b in data.items() if n.endswith('.class')}==SPEC['ports'][v]['classes'] and all(n in data and digest(data[n])==h for n,h in SPEC['ports'][v]['resources'].items()):
                    print(v,'reusing verified source-compiled cache',flush=True);return cached
            except (OSError,RuntimeError,zipfile.BadZipFile):pass
        port=work/'ports'/v;shutil.copytree(HERE/'ports'/v,port)
        for n in ('gradlew','LICENSE'):shutil.copy2(ROOT/n,port/n)
        shutil.copy2(ROOT/'gradle/wrapper/gradle-wrapper.jar',port/'gradle/wrapper/gradle-wrapper.jar')
        (port/'gradle.properties').write_text(f'org.gradle.jvmargs=-Xmx3G -XX:ActiveProcessorCount={workers} -Dfile.encoding=UTF-8\norg.gradle.parallel=true\norg.gradle.daemon=true\norg.gradle.daemon.idletimeout=60000\norg.gradle.workers.max={workers}\norg.gradle.java.installations.auto-download=false\n')
        launcher=java21 if v in ('1.20.2','1.20.3','1.20.5') else a.jdk
        env=dict(os.environ,JAVA_HOME=str(launcher),PATH=str(launcher/'bin')+os.pathsep+os.environ['PATH'])
        args=['bash','./gradlew','--parallel','--console=plain',f'--max-workers={workers}','-Dorg.gradle.java.installations.paths='+','.join(map(str,(java17,java21,a.jdk))),'-Dorg.gradle.java.installations.auto-download=false','jar']
        if os.environ.get('TABBUSO_BUILD_OFFLINE')=='1':args.insert(2,'--offline')
        command(args,logs/(v+'.log'),cwd=port,env=env)
        candidates=list((port/'build/libs').glob('Tabbuso-NeoForge-*.jar'));need(len(candidates)==1,'Unexpected renderer outputs '+v)
        jar=candidates[0];data=entries(jar); actual={n:digest(b) for n,b in data.items() if n.endswith('.class')}; expected=SPEC['ports'][v]['classes']; differences=sorted(n for n in actual.keys()|expected.keys() if actual.get(n)!=expected.get(n));
        (logs/(v+'-parity.json')).write_text(json.dumps({'classes':len(actual),'differences':differences,'jar_sha256':sha(jar)},indent=2)+'\n')
        need(not differences,'Compiled class mismatch '+v+': '+str(differences[:8]))
        for n,h in SPEC['ports'][v]['resources'].items():need(n in data and digest(data[n])==h,'Resource mismatch '+v+' '+n)
        tmp=cache/(key+'.'+str(os.getpid())+'.tmp');shutil.copy2(jar,tmp);os.replace(tmp,cached)
        print(v,'compiled, exact standalone class parity',len(actual),flush=True);return jar
    built={};errors={}
    for v,f in scheduler.run(versions,compile_port):
        try:built[v]=f.result()
        except Exception as e:errors[v]=str(e);print(v,'FAILED',e,flush=True)
    need(not errors,'Port compilation/parity failures: '+str(errors))
    return assemble(a,work,{v:built[v] for v in versions})

def assemble(a,work,built):
    versions=list(built);tools=work/'tools';bootstrap=work/'bootstrap';relocated=work/'relocated';logs=work/'logs'
    for d in (tools,bootstrap,relocated):d.mkdir()
    javac=a.jdk/'bin/javac';java=a.jdk/'bin/java'
    command([javac,'--release','17','-cp',a.asm,'-d',tools,HERE/'Relocate86.java'],logs/'relocator.log')
    command([javac,'--release','8','-proc:none','-cp',a.asm+os.pathsep+a.mixin,'-d',bootstrap,*sorted(HERE.glob('Neo*.java'))],logs/'bootstrap.log')
    tool=[java,'-cp',str(tools)+os.pathsep+a.asm,'Relocate86'];table=work/'renderers.tsv';table.write_text(''.join(v+'\t'+str(p)+'\n' for v,p in built.items())); shared=work/'shared.txt'
    command([*tool,'entrypoints',bootstrap,built['1.20.2']],logs/'entrypoint.log');command([*tool,relocated,table,shared],logs/'relocation.log')
    need(shared.read_text().splitlines()==SHARED,'Unexpected shared class set')
    data=entries(a.base);original=dict(data)
    for d in (relocated,bootstrap):
        for p in sorted(d.rglob('*.class')):add(data,p.relative_to(d).as_posix(),p.read_bytes())
    actual={n:digest(b) for n,b in data.items() if n.startswith(PREFIX) and n.endswith('.class') and '/core/' not in n};expected=SPEC['relocated_classes'];diff=sorted(n for n in actual.keys()|expected.keys() if actual.get(n)!=expected.get(n));need(not diff,'Relocated class mismatch '+str(diff[:10]))
    add(data,'tabbuso-neo-versions.txt',(''.join(v+'\n' for v in versions)).encode())
    for v,jar in built.items():
        items=entries(jar);cfg=json.loads(items['tabbuso.mixins.json']);ns='v'+v.replace('.','_');names=cfg['client'];need(names and not cfg.get('mixins') and not cfg.get('server'),'Unexpected mixin layout '+v)
        for n in names:need(PREFIX+'mixin/'+ns+'/'+n.replace('.','/')+'.class' in data,'Missing mixin '+v+' '+n)
        need(PREFIX+ns+'/NeoTabbuso.class' in data,'Missing delegate '+v)
        add(data,'tabbuso-neo-'+v+'-mixins.txt',(''.join(ns+'.'+n+'\n' for n in names)).encode())
        for n,b in items.items():
            if n.startswith('assets/'):need(data.get(n)==b,'Asset mismatch '+v+' '+n)
    cfg={'required':True,'minVersion':'0.8','package':'au.magg.tabbuso.neo.mixin','compatibilityLevel':'JAVA_8','plugin':'au.magg.tabbuso.neo.bootstrap.NeoSelector','injectors':{'defaultRequire':1}}
    add(data,'tabbuso.neoforge.mixins.json',(json.dumps(cfg,indent=2)+'\n').encode())
    toml='modLoader="javafml"\nloaderVersion="[1,)"\nlicense="GPL-3.0-only"\n\n[[mods]]\nmodId="tabbuso"\nversion="'+VERSION+'"\ndisplayName="Tabbuso"\n\n[[mixins]]\nconfig="tabbuso.neoforge.mixins.json"\n'
    exact=','.join('['+v+']' for v in versions)
    add(data,'META-INF/mods.toml',toml.encode())
    for n,required in [('META-INF/neoforge.mods.toml','type="required"')]:
        deps='\n[[dependencies.tabbuso]]\nmodId="minecraft"\n'+required+'\nversionRange="'+exact+'"\nordering="NONE"\nside="CLIENT"\n\n[[dependencies.tabbuso]]\nmodId="neoforge"\n'+required+'\nversionRange="[20.2,)"\nordering="NONE"\nside="CLIENT"\n'
        add(data,n,(toml+deps).encode())
    add(data,'pack.mcmeta',(HERE/'pack.mcmeta').read_bytes())
    manifest=data['META-INF/MANIFEST.MF'].decode();need('MixinConfigs:' not in manifest,'Unexpected original manifest');data['META-INF/MANIFEST.MF']=(manifest.rstrip('\r\n')+'\r\nMixinConfigs: tabbuso.neoforge.mixins.json\r\n\r\n').encode()
    meta=json.loads(data['fabric.mod.json']);need(len(meta['depends']['minecraft'])==73 and '=1.7.2' in meta['depends']['minecraft'] and '=26.4' in meta['depends']['minecraft'],'Fabric matrix changed');meta['version']=VERSION;meta['description']='Customisable, high-performance player list with independent GUI scaling and GPU texture caching.';data['fabric.mod.json']=(json.dumps(meta,indent=2)+'\n').encode()
    need(all(data[n]==b for n,b in original.items() if n not in ('fabric.mod.json','META-INF/MANIFEST.MF')),'Fabric entries changed')
    need(not any(n.startswith('au/magg/tabbench/') or n.startswith(PREFIX) and ('/v1_20_1/' in n or n.endswith('/ForgeEntry.class')) for n in data),'Unexpected legacy NeoForge or benchmark entry')
    from command_branding import apply as apply_command_branding
    branding=apply_command_branding(data)
    pack(a.output,data);report={'command_branding':branding,'version':VERSION,'jar_sha256':sha(a.output),'jar_bytes':a.output.stat().st_size,'fabric_targets':73,'neoforge_targets':versions,'standalone_class_parity':True,'relocated_noncore_class_parity':True,'shared_classes':SHARED,'fabric_entries_preserved':True,'legacy_neoforge_1.20.1':'excluded'}
    (a.output.parent.parent/'neoforge-build-manifest.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report,indent=2),flush=True);return report

def main():
    p=argparse.ArgumentParser();p.add_argument('--jdk',type=Path,required=True);p.add_argument('--asm',required=True);p.add_argument('--mixin',required=True);p.add_argument('--base',type=Path,required=True);p.add_argument('--output',type=Path,required=True);a=p.parse_args();a.output=a.output.resolve();a.output.parent.mkdir(parents=True,exist_ok=True);build(a)

if __name__=='__main__':main()

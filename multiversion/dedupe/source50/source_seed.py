import concurrent.futures,hashlib,json,os,re,shutil,subprocess,sys,time,zipfile,tempfile,urllib.request,urllib.parse
from pathlib import Path
HERE=Path(__file__).resolve().parent
SPEC=json.loads((HERE/'versions.json').read_text())
RES=json.loads((HERE/'seed-resources.json').read_text())
BOOT=json.loads((HERE/'bootstrap-hashes.json').read_text())
def need(ok,msg):
    if not ok:raise RuntimeError(msg)
def digest(b):return hashlib.sha256(b).hexdigest()
def sha(p):return digest(p.read_bytes())
def writejson(p,data):p.write_text(json.dumps(data,indent=2)+'\n')
def emit(*a):print(*a,flush=True)
def command(args,log,cwd=None,env=None,timeout=1200):
    with log.open('w') as f:
        p=subprocess.run([str(x) for x in args],cwd=cwd,env=env,stdout=f,stderr=subprocess.STDOUT,timeout=timeout)
    need(p.returncode==0,'Command failed; see '+str(log))
def class_entries(path):
    with zipfile.ZipFile(path) as z:
        need(z.testzip() is None and len(set(z.namelist()))==len(z.namelist()),'Invalid archive '+str(path))
        return {n:z.read(n) for n in z.namelist() if n.endswith('.class')}
def validate_classes(data,expected,release):
    return {'missing':sorted(set(expected)-set(data)),'extra':sorted(set(data)-set(expected)),'wrong_major':{n:int.from_bytes(b[6:8],'big') for n,b in data.items() if b[:4]!=b'\xca\xfe\xba\xbe' or int.from_bytes(b[6:8],'big')!=release+44},'exact':sum(digest(data[n])==expected[n] for n in expected.keys()&data.keys()),'different':sorted(n for n in expected.keys()&data.keys() if digest(data[n])!=expected[n])}
def pack(out,entries):
    with zipfile.ZipFile(out,'w',compression=8,compresslevel=9) as z:
        for n,b in sorted(entries.items()):
            i=zipfile.ZipInfo(n,(1980,1,1,0,0,0));i.compress_type=8;z.writestr(i,b,compresslevel=9)
def relocate(s,ns):
    return re.sub(r'au\.magg\.tabbuso(?:\.mixin(?=\.|\s*;|\s*"))?',lambda m:'au.magg.tabbuso.'+('mixin.'+ns if m.group().endswith('.mixin') else ns),s)
def prepare_source(repo,dest,v):
    source=repo/SPEC[v]['source'];shutil.copytree(source,dest/'src/main');main=dest/'src/main';ns='v'+v.replace('.','_')
    client,=main.joinpath('java').rglob('TabbusoClient.java');text=client.read_text()
    if v!='1.21.11' and re.search(r'^package au\.magg\.tabbuso;',text,re.M):
        for p in main.joinpath('java').rglob('*.java'):p.write_text(relocate(p.read_text(),ns))
        p=main/'resources/tabbuso.mixins.json';m=json.loads(p.read_text());m['package']='au.magg.tabbuso.mixin.'+ns;writejson(p,m)
        p=main/'resources/fabric.mod.json';m=json.loads(p.read_text());m['entrypoints']['client']=['au.magg.tabbuso.'+ns+'.TabbusoClient'];writejson(p,m)
    expected='au.magg.tabbuso.'+(ns+'.' if v!='1.21.11' else '')+'TabbusoClient'
    m=json.loads((main/'resources/fabric.mod.json').read_text());need(m['entrypoints']['client']==[expected],'Wrong entrypoint '+v)
    cfg=json.loads((main/'resources/tabbuso.mixins.json').read_text());selected=cfg['client'];key='tabbuso-baseline-mixins.txt' if v=='1.21.11' else ('tabbuso-native-' if SPEC[v]['native'] else 'tabbuso-backport-')+v+'-mixins.txt';expected_lines=RES[key].splitlines();actual_lines=[(ns+'.' if v!='1.21.11' else '')+s for s in selected]
    return {'registry_matches_seed':actual_lines==expected_lines,'registry_source':actual_lines,'registry_seed':expected_lines,'asset_differences':[str(p.relative_to(main/'resources')) for p in (main/'resources/assets').rglob('*') if p.is_file() and p.read_bytes()!=RES.get(str(p.relative_to(main/'resources')),'').encode()]}
def prepare_gradle(repo,dest,v,mappings):
    for n in ('gradle','gradlew','LICENSE'):
        p=repo/n
        if p.is_dir():shutil.copytree(p,dest/n)
        else:shutil.copy2(p,dest/n)
    text=(HERE/'template.gradle').read_text();text=text.replace('options.release = 21','options.release = '+str(SPEC[v]['release']))
    if v!='1.21.11':text,n=re.subn(r'^\s*modCompileOnly\([^\n]*modmenu[^\n]*\n','\n',text,flags=re.M);need(n==1,'Mod Menu template mismatch')
    if v in ('1.14','1.14.1','1.14.2','1.14.3'):
        p=mappings/(v+'.jar');need(p.is_file(),'Missing composed mapping '+v);text=text.replace('mappings loom.officialMojangMappings()','mappings files('+json.dumps(str(p))+')')
    (dest/'build.gradle').write_text(text);shutil.copy2(HERE/'settings.gradle',dest/'settings.gradle')
    props=(HERE/'template.properties').read_text()
    for k,val in [('minecraft_version',v),('mod_version','1.3.0-test.31'),('org.gradle.jvmargs','-Xmx3G -Dfile.encoding=UTF-8'),('org.gradle.workers.max','2')]:
        props,n=re.subn(r'^'+re.escape(k)+r'=.*$',k+'='+val,props,flags=re.M);need(n==1,'Missing property '+k)
    (dest/'gradle.properties').write_text(props)

DEPS=json.loads((HERE/'native-dependencies.json').read_text())
REPLAY=json.loads((HERE/'replay.json').read_text())
ORDER=json.loads((HERE/'seed-order.json').read_text())
LOG4J='org/apache/logging/log4j/log4j-api/2.17.1/log4j-api-2.17.1.jar'
def dependency_cache():
    return Path(os.environ.get('TABBUSO_SOURCE_DEP_CACHE',str(Path.home()/'.cache/tabbuso/source-dependencies'))).resolve()
def get_json(url):
    with urllib.request.urlopen(url,timeout=45) as r:return json.load(r)
def fetch(path,expected=None,client_url=None):
    need(not Path(path).is_absolute() and '..' not in Path(path).parts,'Unsafe dependency path')
    dest=dependency_cache()/path
    if dest.is_file() and (expected is None or sha(dest)==expected) and zipfile.is_zipfile(dest):return dest
    need(os.environ.get('TABBUSO_BUILD_OFFLINE')!='1','Missing offline dependency '+path)
    urls=[client_url] if client_url else [base+urllib.parse.quote(path,safe='/+') for base in ('https://libraries.minecraft.net/','https://maven.fabricmc.net/','https://repo.maven.apache.org/maven2/','https://maven.terraformersmc.com/releases/')]
    dest.parent.mkdir(parents=True,exist_ok=True)
    errors=[]
    for url in urls:
        tmp=None
        try:
            with urllib.request.urlopen(url,timeout=60) as r,tempfile.NamedTemporaryFile(dir=dest.parent,delete=False) as f:
                tmp=Path(f.name);shutil.copyfileobj(r,f)
            need(zipfile.is_zipfile(tmp) and (expected is None or sha(tmp)==expected),'Dependency hash or ZIP mismatch '+path)
            os.replace(tmp,dest);return dest
        except Exception as e:errors.append(str(e))
        finally:
            if tmp is not None:tmp.unlink(missing_ok=True)
    raise RuntimeError('Could not acquire '+path+': '+str(errors))
def resolve_dependencies():
    resolved={};manifest=None
    for v,rows in DEPS.items():
        cp=[]
        for row in rows:
            path=row['path'];h=row['sha256'];key=(path,h)
            if key not in resolved:
                url=None
                dest=dependency_cache()/path
                if path.startswith('com/mojang/minecraft/') and not (dest.is_file() and sha(dest)==h):
                    need(os.environ.get('TABBUSO_BUILD_OFFLINE')!='1','Missing offline native client '+v)
                    if manifest is None:manifest=get_json('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json')
                    version,=[x for x in manifest['versions'] if x['id']==v];url=get_json(version['url'])['downloads']['client']['url']
                resolved[key]=fetch(path,h,url)
            cp.append(resolved[key])
        yield v,cp
def build_seed(repo,jdk):
    repo=Path(repo).resolve();jdk=Path(jdk).resolve();javac=jdk/'bin/javac'
    compiler=subprocess.check_output([javac,'-version'],text=True,stderr=subprocess.STDOUT).strip()
    need(re.match(r'javac 25(?:[.\s]|$)',compiler),'JDK 25 required')
    override=os.environ.get('TABBUSO_SOURCE_WORK')
    parent=Path(override).resolve() if override else repo/'build/source-work'
    parent.mkdir(parents=True,exist_ok=True);work=Path(tempfile.mkdtemp(prefix='compile-',dir=parent))
    emit('Source compilation work:',work)
    result={'compiler':compiler,'results':{},'status':'preparing'};mp=work/'source-build-manifest.json';writejson(mp,result)
    cp=dict(resolve_dependencies())
    bootstrap_cp=[]
    for name in ('fabric-loader','sponge-mixin','asm-tree','asm'):
        candidates=[p for p in cp['26.4'] if p.parent.parent.name==name and p.name.endswith('.jar')]
        need(len(candidates)==1,'Unexpected bootstrap dependency '+name);bootstrap_cp.append(candidates[0])
    bootstrap_cp.append(fetch(LOG4J))
    sources=sorted((repo/'multiversion/backports/1.14-1.17.1/bootstrap').glob('*.java'))+sorted((repo/'multiversion/src/au/magg/tabbuso/mixin').glob('*.java'))
    need(len(sources)==6,'Unexpected bootstrap source inventory')
    dest=work/'bootstrap-classes';dest.mkdir()
    command([javac,'--release','8','-proc:none','-cp',os.pathsep.join(map(str,bootstrap_cp)),'-d',dest,*sources],work/'bootstrap-compile.log')
    bootstrap_data={p.relative_to(dest).as_posix():p.read_bytes() for p in dest.rglob('*.class')}
    pack(work/'bootstrap.jar',bootstrap_data)
    need(sha(work/'bootstrap.jar')==REPLAY['inputs']['bootstrap.jar'],'Bootstrap differs from Stage 48 verified source compilation')
    mappings=work/'mappings'
    compiled_cache=dependency_cache().parent/'source-compiled'/hashlib.sha256(compiler.encode()).hexdigest()[:16]
    compiled_cache.mkdir(parents=True,exist_ok=True)
    force=os.environ.get('TABBUSO_SOURCE_FORCE')=='1'
    def cached(v):
        h=REPLAY['inputs']['results/'+v+'/classes.jar'];p=compiled_cache/(h+'.jar')
        return p if not force and p.is_file() and sha(p)==h else None
    if any(cached(v) is None for v in ('1.14','1.14.1','1.14.2','1.14.3')):
        command([sys.executable,repo/'multiversion/backports/1.14-1.17.1/compose-mappings.py',mappings],work/'mapping-build.log',timeout=300)
    env=os.environ.copy();env['JAVA_HOME']=str(jdk);env['PATH']=str(jdk/'bin')+os.pathsep+env['PATH']
    def compile_one(v):
        folder=work/'results'/v;folder.mkdir(parents=True);dest=work/'projects'/v
        hit=cached(v)
        if hit is not None:
            data=class_entries(hit);writejson(folder/'result.json',{'status':'cached','sha256':sha(hit),'classes':len(data)});emit(v,'reusing verified source-compiled cache',len(data),'classes');return v,data,'cached'
        dest.mkdir(parents=True)
        r=prepare_source(repo,dest,v);need(r['registry_matches_seed'] and not r['asset_differences'],'Source resource mismatch '+v)
        release=SPEC[v]['release'];emit(v,'compiling with',compiler,'--release',release)
        if SPEC[v]['native']:
            classes=dest/'classes';classes.mkdir();sources=[p for p in sorted((dest/'src/main/java').rglob('*.java')) if p.name!='TabModMenu.java']
            command([javac,'--release',str(release),'-proc:none','-cp',os.pathsep.join(map(str,cp[v])),'-d',classes,*sources],folder/'compile.log',timeout=300)
            data={p.relative_to(classes).as_posix():p.read_bytes() for p in classes.rglob('*.class')}
        else:
            prepare_gradle(repo,dest,v,mappings)
            cmd=['bash','./gradlew','--no-daemon','--console=plain','--max-workers=2','-Dorg.gradle.java.installations.paths='+str(jdk),'-Dorg.gradle.java.installations.auto-download=false','remapJar']
            if os.environ.get('TABBUSO_BUILD_OFFLINE')=='1':cmd.insert(2,'--offline')
            command(cmd,folder/'compile.log',cwd=dest,env=env)
            need('Cannot remap ' not in (folder/'compile.log').read_text(errors='replace'),'Unresolved remapping '+v)
            jars=[p for p in (dest/'build/libs').glob('*.jar') if not p.name.endswith(('-dev.jar','-sources.jar','-javadoc.jar'))]
            need(len(jars)==1,'Unexpected Gradle output '+v);data=class_entries(jars[0])
        archive=folder/'classes.jar';pack(archive,data)
        r.update(validate_classes(data,SPEC[v]['classes'],release))
        r['sha256']=sha(archive);writejson(folder/'result.json',r)
        need(r['sha256']==REPLAY['inputs']['results/'+v+'/classes.jar'],'Compiled output differs from Stage 48: '+v)
        cpout=compiled_cache/(r['sha256']+'.jar');fd,tmp=tempfile.mkstemp(dir=compiled_cache);os.close(fd)
        try:shutil.copy2(archive,tmp);os.replace(tmp,cpout)
        finally:Path(tmp).unlink(missing_ok=True)
        shutil.rmtree(dest)
        emit(v,'compiled and matched Stage 48',len(data),'classes')
        return v,data,'compiled'
    def ram():
        return int(re.search(r'^MemAvailable:\s+(\d+)',Path('/proc/meminfo').read_text(),re.M)[1])//1024
    jobs=int(os.environ.get('TABBUSO_SOURCE_JOBS','4'));need(1<=jobs<=4,'Source build jobs must be 1–4')
    jobs=min(jobs,max(1,len(os.sched_getaffinity(0))//3))
    rebuilt=dict(bootstrap_data);queue=list(SPEC);pending={}
    result['status']='compiling';writejson(mp,result)
    with concurrent.futures.ThreadPoolExecutor(max_workers=jobs) as pool:
        while queue or pending:
            while queue and len(pending)<jobs and ram()>=11264:
                v=queue.pop(0);pending[pool.submit(compile_one,v)]=v;time.sleep(.2)
            if not pending:raise RuntimeError('Insufficient RAM to compile remaining versions')
            done,_=concurrent.futures.wait(pending,timeout=3,return_when=concurrent.futures.FIRST_COMPLETED)
            for f in done:
                v=pending.pop(f)
                try:
                    _,data,kind=f.result();need(not set(data)&set(rebuilt),'Duplicate rebuilt classes '+v);rebuilt.update(data);result['results'][v]={'status':kind,'classes':len(data)}
                except Exception as e:
                    result['results'][v]={'status':'failed','error':str(e)};writejson(mp,result);raise
                writejson(mp,result)
    need(set(rebuilt)=={n for n in ORDER if n.endswith('.class')}-set(REPLAY['missing']),'Unexpected rebuilt seed inventory')
    seed=work/'source-seed.jar'
    with zipfile.ZipFile(seed,'w',compression=8,compresslevel=9) as z:
        for n in ORDER:
            if n in REPLAY['missing']:continue
            b=rebuilt[n] if n.endswith('.class') else RES[n].encode()
            i=zipfile.ZipInfo(n,(1980,1,1,0,0,0));i.create_system=3;i.compress_type=8;z.writestr(i,b,compresslevel=9)
    result.update(status='pass',compiled_versions=sum(r['status']=='compiled' for r in result['results'].values()),cached_versions=sum(r['status']=='cached' for r in result['results'].values()),seed_sha256=sha(seed),seed_bytes=seed.stat().st_size,source_classes=len(rebuilt));writejson(mp,result)
    emit('Source seed assembled:',seed,result['seed_sha256'])
    return seed

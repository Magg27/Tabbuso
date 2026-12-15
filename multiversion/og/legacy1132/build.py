import hashlib,json,os,re,shutil,subprocess,sys,tempfile,urllib.request,zipfile
from pathlib import Path
HERE=Path(__file__).resolve().parent
BASE='f52e12634aa258a0a59d9e562779bd06db2521de75c8e891083a1a5c450965ff'
VERSION='1.3.0-test.44'
MAVEN='https://repo.legacyfabric.net/legacyfabric/net/legacyfabric/'
def need(ok,msg):
    if not ok:raise RuntimeError(msg)
def digest(b):return hashlib.sha256(b).hexdigest()
def sha(p):return digest(p.read_bytes())
def pack(out,data):
    with zipfile.ZipFile(out,'w',compression=8,compresslevel=9) as z:
        for n,b in data.items():
            i=zipfile.ZipInfo(n,(1980,1,1,0,0,0));i.create_system=3;i.compress_type=8;z.writestr(i,b,compresslevel=9)
def readzip(p):
    with zipfile.ZipFile(p) as z:
        need(z.testzip() is None and len(z.namelist())==len(set(z.namelist())),'Invalid archive '+str(p));return {n:z.read(n) for n in z.namelist() if not n.endswith('/')}
def maptext(kind,expected):
    cache=Path(os.environ.get('TABBUSO_SOURCE_DEP_CACHE',str(Path.home()/'.cache/tabbuso/source-dependencies')))/'legacy1132';cache.mkdir(parents=True,exist_ok=True)
    p=cache/(kind+'.tiny')
    if p.is_file() and sha(p)==expected:return p.read_text()
    need(os.environ.get('TABBUSO_BUILD_OFFLINE')!='1','Missing offline mapping '+kind)
    url=MAVEN+('yarn/1.13.2%2Bbuild.604/yarn-1.13.2%2Bbuild.604-v2.jar' if kind=='yarn' else 'intermediary/1.13.2/intermediary-1.13.2.jar')
    import io
    with urllib.request.urlopen(url,timeout=60) as r:raw=r.read(32*1024*1024+1)
    need(len(raw)<=32*1024*1024,'Mapping archive too large')
    with zipfile.ZipFile(io.BytesIO(raw)) as z:
        n,=[n for n in z.namelist() if n.endswith('.tiny')];t=z.read(n).decode()
    need(digest(t.encode())==expected,'Mapping content checksum mismatch '+kind);p.write_text(t);return t

def mappings(y,i):
    delta=json.loads((HERE/'mapping-delta.json').read_text());need(digest(y.encode())==delta['yarn_sha256'] and digest(i.encode())==delta['intermediary_sha256'],'Mapping inputs differ')
    yl=y.splitlines();il=i.splitlines();need(yl[0]=='tiny\t2\t0\tintermediary\tnamed' and il[0]=='v1\tofficial\tintermediary','Wrong mappings namespaces')
    cl={};ym={};owner=None
    for l in yl[1:]:
        a=l.split('\t')
        if a[0]=='c':owner=a[1];cl[owner]=a[2]
        elif len(a)>=5 and a[0]=='' and a[1] in ('m','f'):ym[owner,a[1],a[2],a[3]]=a[4]
    official={a[1]:a[2] for l in il[1:] if (a:=l.split('\t'))[0]=='CLASS'};groups={c:[] for c in official.values()};seen=set();md={tuple(r[:-1]):r[-1] for r in delta['members']};cd=delta['class_names']
    for l in il[1:]:
        a=l.split('\t')
        if a[0] not in ('FIELD','METHOD'):continue
        k='f' if a[0]=='FIELD' else 'm';c=official[a[1]];d=re.sub(r'L([^;]+);',lambda m:'L'+official.get(m[1],m[1])+';',a[2]);src=a[4];key=c,k,d,src
        if key in seen:continue
        seen.add(key);groups[c].append((k,d,src,md.get(key,ym.get(key,src))))
    lines=[yl[0]]
    for c,rows in sorted(groups.items()):
        lines.append('c\t'+c+'\t'+cd.get(c,cl.get(c,c)));lines.extend('\t'+'\t'.join(row) for row in rows)
    result=('\n'.join(lines)+'\n').encode();need(digest(result)==delta['result_sha256'],'Generated mapping differs from tested mapping');return result

def combine(base,legacy,gate,out):
    b=readzip(base);l=readzip(legacy);expected=json.loads((HERE/'pilot-entries.json').read_text());new={n:x for n,x in l.items() if n.endswith('.class') and (n.startswith('au/magg/tabbuso/v1_13_2/') or n.startswith('au/magg/tabbuso/mixin/v1_13_2/'))}
    need(set(new)==set(expected),'Unexpected legacy class inventory');need(not set(new)&set(b),'Legacy namespace collision');need(all(x[:4]==b'\xca\xfe\xba\xbe' and x[6:8]==b'\x004' for x in new.values()),'Legacy classes must target Java 8')
    need(all(n in new or n.startswith('au/magg/tabbuso/core/') for n in l if n.endswith('.class')),'Unexpected legacy class');need(not any(n.endswith('.refmap.json') for n in l),'Unexpected legacy refmap');need(all(b.get(n)==x for n,x in l.items() if n.startswith('au/magg/tabbuso/core/')),'Duplicate core mismatch')
    need(gate[:4]==b'\xca\xfe\xba\xbe' and gate[6:8]==b'\x004','Wrong bootstrap bytecode target')
    meta=json.loads(b['fabric.mod.json']);need(meta['version']=='1.3.0-test.41' and len(meta['depends']['minecraft'])==49,'Wrong Fabric base metadata');meta['version']=VERSION;meta['description']='Experimental universal renderer for 50 Minecraft releases from 1.13.2 to 26.4.';meta['depends']['minecraft'].insert(0,'=1.13.2');b['fabric.mod.json']=(json.dumps(meta,indent=2)+'\n').encode()
    mix=json.loads(l['tabbuso.legacy-pilot.mixins.json']);need(mix['package']=='au.magg.tabbuso.mixin.v1_13_2' and set(mix['client'])=={'PlayerListProfileMixin','TabImmediateTargetMixin','LegacyCommandMixin','TabConfigTickMixin','TabChatMenuMixin'},'Unexpected legacy mixins')
    b['tabbuso-backport-1.13.2-mixins.txt']=(''.join('v1_13_2.'+n+'\n' for n in mix['client'])).encode();b['au/magg/tabbuso/bootstrap/VersionGate.class']=gate;b.update(new)
    for n in mix['client']:need('au/magg/tabbuso/mixin/v1_13_2/'+n+'.class' in b,'Missing mixin '+n)
    out.parent.mkdir(parents=True,exist_ok=True);pack(out,b)
    return {'version':VERSION,'jar_sha256':sha(out),'jar_bytes':out.stat().st_size,'legacy_classes':len(new),'legacy_classes_exact':sum(digest(x)==expected[n] for n,x in new.items()),'legacy_classes_changed':[n for n,x in new.items() if digest(x)!=expected[n]],'declared_versions':50}

def run_build(root,jdk,base,out):
    need(sha(base)==BASE,'Fabric/Quilt base checksum mismatch');need(re.match(r'javac 25(?:[.\s]|$)',subprocess.check_output([str(jdk/'bin/javac'),'-version'],text=True,stderr=subprocess.STDOUT)),'JDK 25 required')
    env=os.environ.copy();env.update(JAVA_HOME=str(jdk),PATH=str(jdk/'bin')+os.pathsep+env['PATH'])
    with tempfile.TemporaryDirectory(prefix='legacy1132-',dir=out.parent.parent) as temp:
        t=Path(temp);project=t/'project';project.mkdir()
        for n in ('src','settings.gradle','build.gradle','gradle.properties'):
            a=HERE/n;dest=project/n
            if a.is_dir():shutil.copytree(a,dest)
            else:shutil.copy2(a,dest)
        for n in ('gradlew','gradle'):
            a=root/n;dest=project/n
            if a.is_dir():shutil.copytree(a,dest)
            else:shutil.copy2(a,dest)
        delta=json.loads((HERE/'mapping-delta.json').read_text());pack(project/'legacy-1.13.2-gui-4ec93b4571b3e211.jar',{'mappings/mappings.tiny':mappings(maptext('yarn',delta['yarn_sha256']),maptext('intermediary',delta['intermediary_sha256']))})
        pack(project/'shared-core.jar',{n:x for n,x in readzip(base).items() if n.startswith('au/magg/tabbuso/core/') and n.endswith('.class')})
        log=out.parent.parent/'legacy1132-compile.log'
        for refresh in (False,True):
            cmd=['bash','./gradlew','--no-daemon','--console=plain']+(['--refresh-dependencies'] if refresh else [])+['compileJava','remapJar']
            with log.open('a') as f:code=subprocess.run(cmd,cwd=project,env=env,stdout=f,stderr=subprocess.STDOUT).returncode
            if code==0:break
            if refresh or 'TABBUSO_MAPPING_CLASSPATH_MISSING' not in log.read_text():break
        need(code==0,'Legacy source compilation failed: '+str(log));jar,=[p for p in (project/'build/libs').glob('*.jar') if not p.name.endswith(('-dev.jar','-sources.jar'))]
        sys.path.insert(0,str(root/'multiversion/dedupe'));from source50.source_seed import fetch
        loader=fetch('net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar','d0c5a082e07410aaff9de7ab196aa6b4236002870f9ba3ad5c1260fcce5110ad')
        classes=t/'gate';classes.mkdir();subprocess.run([str(jdk/'bin/javac'),'--release','8','-proc:none','-cp',str(loader),'-d',str(classes),str(HERE/'VersionGate.java')],check=True,env=env)
        report=combine(base,jar,(classes/'au/magg/tabbuso/bootstrap/VersionGate.class').read_bytes(),out);(out.parent.parent/'og-build-manifest.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report,indent=2),flush=True)

if __name__=='__main__':
    root,jdk,base,out=map(lambda p:Path(p).resolve(),sys.argv[1:]);out.parent.mkdir(parents=True,exist_ok=True);run_build(root,jdk,base,out)

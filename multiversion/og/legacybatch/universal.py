import argparse,concurrent.futures,hashlib,io,json,os,re,shutil,subprocess,sys,tempfile,urllib.parse,urllib.request,zipfile
from pathlib import Path
HERE=Path(__file__).resolve().parent
sys.path.insert(0,str(HERE.parents[1]))
from resource_scheduler import Scheduler
ROOT=HERE.parents[2]
BASE='d9aa6ea75c29a7c12744edd3944e9e2be92fe12ff9655c10181ac38d29d6077a'
VERSION='1.3.0-test.46'
TARGETS=['1.9.4','1.10.2','1.11.2','1.12.2']
FAMILY={'1.11.2':'1.10.2'}
MIXINS=['PlayerListProfileMixin','TabImmediateTargetMixin','LegacyCommandMixin','TabConfigTickMixin','TabChatMenuMixin']
def need(ok,msg):
    if not ok:raise RuntimeError(msg)
def sha(b):return hashlib.sha256(b).hexdigest()
def readzip(p):
    with zipfile.ZipFile(p) as z:
        need(z.testzip() is None and len(z.namelist())==len(set(z.namelist())),'Invalid JAR '+str(p))
        return {n:z.read(n) for n in z.namelist() if not n.endswith('/')}
def pack(p,data):
    p.parent.mkdir(parents=True,exist_ok=True)
    with zipfile.ZipFile(p,'w',compression=8,compresslevel=9) as z:
        for n,b in data.items():
            i=zipfile.ZipInfo(n,(1980,1,1,0,0,0));i.create_system=3;i.compress_type=8;z.writestr(i,b,compresslevel=9)
def tag(v):return 'v'+v.replace('.','_')
def fetchmap(v,kind,d):
    cache=Path(os.environ.get('TABBUSO_SOURCE_DEP_CACHE',str(Path.home()/'.cache/tabbuso/source-dependencies')))/'legacybatch'/v;cache.mkdir(parents=True,exist_ok=True)
    expected=d[kind+'_sha256'];p=cache/(kind+'.tiny')
    if p.is_file() and sha(p.read_bytes())==expected:return p.read_text()
    need(os.environ.get('TABBUSO_BUILD_OFFLINE')!='1','Missing offline mapping '+str(p))
    vers=urllib.parse.quote(d['yarn_version'] if kind=='yarn' else v,safe='');suffix='-v2' if kind=='yarn' else ''
    url='https://repo.legacyfabric.net/legacyfabric/net/legacyfabric/'+kind+'/'+vers+'/'+kind+'-'+vers+suffix+'.jar'
    with urllib.request.urlopen(url,timeout=60) as r:b=r.read(32*1024*1024+1)
    need(len(b)<=32*1024*1024,'Mapping archive too large')
    with zipfile.ZipFile(io.BytesIO(b)) as z:
        n,=[n for n in z.namelist() if n.endswith('.tiny')];raw=z.read(n)
    need(sha(raw)==expected,'Mapping download checksum mismatch '+v+' '+kind);p.write_bytes(raw);return raw.decode()
def parse(t):
    c={};m={};owner=None
    for l in t.splitlines()[1:]:
        a=l.split('\t')
        if a[0]=='c':owner=a[1];c[owner]=a[2]
        elif len(a)>=5 and a[0]=='' and a[1] in ('m','f'):m[owner,a[1],a[2],a[3]]=a[4]
    return c,m
def mappings(y,i,d,preferred):
    need(sha(y.encode())==d['yarn_sha256'] and sha(i.encode())==d['intermediary_sha256'],'Wrong mapping inputs')
    cl,ym=parse(y);il=i.splitlines();need(il[0]=='v1\tofficial\tintermediary','Unexpected mapping namespace')
    official={a[1]:a[2] for l in il[1:] if (a:=l.split('\t'))[0]=='CLASS'};groups={c:[] for c in official.values()};seen=set();md={tuple(r[:-1]):r[-1] for r in d['members']};cd=d['class_names']
    for l in il[1:]:
        a=l.split('\t')
        if a[0] not in ('FIELD','METHOD'):continue
        k='f' if a[0]=='FIELD' else 'm';c=official[a[1]];desc=re.sub(r'L([^;]+);',lambda m:'L'+official.get(m[1],m[1])+';',a[2]);src=a[4];key=c,k,desc,src
        if key in seen:continue
        seen.add(key);groups[c].append((k,desc,src,md.get(key,ym.get(key,src))))
    lines=['tiny\t2\t0\tintermediary\tnamed']
    for c,rows in sorted(groups.items()):
        lines.append('c\t'+c+'\t'+cd.get(c,cl.get(c,c)));lines.extend('\t'+'\t'.join(row) for row in sorted(rows,key=lambda r:((c,*r[:3]) not in preferred,*r[:3])))
    result=('\n'.join(lines)+'\n').encode();need(sha(result)==d['result_sha256'],'Reconstructed mapping differs');return result
def normalize(b,v):
    pos=10;out=bytearray(b[:10]);i=1;count=int.from_bytes(b[8:10],'big');sizes={3:4,4:4,5:8,6:8,7:2,8:2,9:4,10:4,11:4,12:4,15:3,16:2,17:4,18:4,19:2,20:2}
    while i<count:
        t=b[pos];pos+=1;out.append(t);i+=1
        if t==1:
            n=int.from_bytes(b[pos:pos+2],'big');pos+=2;x=b[pos:pos+n];pos+=n;x=x.replace(tag(v).encode(),b'vNORMAL');out.extend(len(x).to_bytes(2,'big'));out.extend(x)
        else:
            n=sizes[t];out.extend(b[pos:pos+n]);pos+=n;i+=t in (5,6)
    return bytes(out)+b[pos:]
def combine(base,ports,gate,out):
    b=readzip(base);need(sha(base.read_bytes())==BASE,'Stage 57 baseline mismatch');meta=json.loads(b['fabric.mod.json']);need(meta['version']=='1.3.0-test.44' and len(meta['depends']['minecraft'])==50,'Unexpected base metadata')
    entries={};mixes={}
    for v in TARGETS:
        z=readzip(ports[v]);t=tag(v);m=json.loads(z['fabric.mod.json']);need(m['id']=='tabbuso' and m['depends']['minecraft']==v,'Wrong pilot metadata '+v)
        new={n:x for n,x in z.items() if n.endswith('.class') and (n.startswith('au/magg/tabbuso/'+t+'/') or n.startswith('au/magg/tabbuso/mixin/'+t+'/'))}
        expected=json.loads((HERE/v/'pilot-entries.json').read_text());need(set(new)==set(expected) and all(sha(x)==expected[n] for n,x in new.items()),'Source build differs from tested standalone '+v)
        need(all(x[:8]==b'\xca\xfe\xba\xbe\x00\x00\x00\x34' for x in new.values()),'Wrong class target '+v)
        need(all(n in new for n in z if n.endswith('.class')) and not any(n.endswith('.refmap.json') for n in z),'Unexpected class or refmap '+v)
        mix=json.loads(z['tabbuso.legacy-pilot.mixins.json']);need(mix['package']=='au.magg.tabbuso.mixin.'+t and mix['client']==MIXINS,'Wrong mixin list '+v);entries[v]=new;mixes[v]=mix['client']
    removed=0
    for v in TARGETS:
        f=FAMILY.get(v,v);t=tag(v);ft=tag(f);new=entries[v]
        if f!=v:
            compared=0
            for n,x in new.items():
                if n.endswith('/TabbusoClient.class'):continue
                other=n.replace('/'+t+'/','/'+ft+'/');need(other in entries[f] and normalize(x,v)==normalize(entries[f][other],f),'Family equivalence failed '+n);compared+=1
            need(compared==28,'Incomplete family comparison');new={n:x for n,x in new.items() if n.endswith('/TabbusoClient.class')};removed+=compared
        need(not set(new)&set(b),'Class collision '+v);b.update(new);b['tabbuso-backport-'+v+'-mixins.txt']=''.join(ft+'.'+n+'\n' for n in mixes[v]).encode()
    need(gate[:8]==b'\xca\xfe\xba\xbe\x00\x00\x00\x34','Wrong gate bytecode')
    b['au/magg/tabbuso/bootstrap/VersionGate.class']=gate;meta['version']=VERSION;meta['description']='Experimental universal renderer for 54 Minecraft releases from 1.9.4 to 26.4.';meta['depends']['minecraft']=['='+v for v in TARGETS]+meta['depends']['minecraft'];b['fabric.mod.json']=(json.dumps(meta,indent=2)+'\n').encode();pack(out,b)
    return {'version':VERSION,'jar_sha256':sha(out.read_bytes()),'jar_bytes':out.stat().st_size,'declared_versions':54,'new_classes':sum(map(len,entries.values()))-removed,'removed_equivalent_classes':removed,'families':FAMILY}
def build_project(root,jdk,base,v,kind,work,preferred,templates=HERE):
    p=work/v/kind;p.parent.mkdir(parents=True,exist_ok=True);shutil.copytree(templates/v/kind,p)
    for n in ('gradlew','gradle'):
        src=root/n;dest=p/n
        if src.is_dir():shutil.copytree(src,dest)
        else:shutil.copy2(src,dest)
    d=json.loads((HERE/v/'mapping-delta.json').read_text());mapping=mappings(fetchmap(v,'yarn',d),fetchmap(v,'intermediary',d),d,preferred);pack(p/d['mapping_filename'],{'mappings/mappings.tiny':mapping})
    if kind=='project':pack(p/'shared-core.jar',{n:b for n,b in readzip(base).items() if n.startswith('au/magg/tabbuso/core/') and n.endswith('.class')})
    env=os.environ.copy();env.update(JAVA_HOME=str(jdk),PATH=str(jdk/'bin')+os.pathsep+env['PATH']);log=work/(v+'-'+kind+'.log')
    for refresh in (False,True):
        cmd=['bash','./gradlew','--no-daemon','--console=plain','--max-workers='+os.environ.get('TABBUSO_FABRIC_WORKERS','2')]+(['--refresh-dependencies'] if refresh else [])+['compileJava','remapJar']
        with log.open('a') as f:rc=subprocess.run(cmd,cwd=p,env=env,stdout=f,stderr=subprocess.STDOUT).returncode
        if rc==0:break
    need(rc==0,'Compilation failed '+v+' '+kind+'; see '+str(log));jars=[x for x in (p/'build/libs').glob('*.jar') if not x.name.endswith(('-dev.jar','-sources.jar'))];need(len(jars)==1,'Expected one remapped JAR');return jars[0]
def preferred_members():
    sys.path.insert(0,str(HERE.parent/'legacy1132'));import build as legacy
    d=json.loads((HERE.parent/'legacy1132/mapping-delta.json').read_text());return set(parse(legacy.mappings(legacy.maptext('yarn',d['yarn_sha256']),legacy.maptext('intermediary',d['intermediary_sha256'])).decode())[1])
def main():
    p=argparse.ArgumentParser();p.add_argument('--jdk',type=Path,required=True);p.add_argument('--asm',required=True);p.add_argument('--brigadier',required=True);p.add_argument('--output',type=Path,required=True);p.add_argument('--allow-core-changes',action='store_true');a=p.parse_args();need(not a.allow_core_changes,'Core changes require a new checkpoint')
    out=a.output.resolve();root=ROOT;need(re.match(r'javac 25(?:[.\s]|$)',subprocess.check_output([str(a.jdk/'bin/javac'),'-version'],text=True,stderr=subprocess.STDOUT)),'JDK 25 required');out.parent.mkdir(parents=True,exist_ok=True)
    base=out.parent.parent/'og60-base/libs/Tabbuso-1.3.0-test.44.jar';base.parent.mkdir(parents=True,exist_ok=True)
    subprocess.run([sys.executable,str(HERE.parent/'legacy1132/universal.py'),'--jdk',str(a.jdk),'--asm',a.asm,'--brigadier',a.brigadier,'--output',str(base)],check=True);need(sha(base.read_bytes())==BASE,'Stage 57 base build mismatch');pref=preferred_members()
    work=Path(tempfile.mkdtemp(prefix='og60-',dir=out.parent.parent));scheduler=Scheduler(HERE.name,'build','TABBUSO_STAGE60_BUILD_JOBS');os.environ['TABBUSO_FABRIC_WORKERS']=str(scheduler.workers)
    ports={}
    for v,f in scheduler.run(TARGETS,lambda v:build_project(root,a.jdk,base,v,'project',work,pref)):
        ports[v]=f.result()
    ports={v:ports[v] for v in TARGETS}
    sys.path.insert(0,str(root/'multiversion/dedupe'));from source50.source_seed import fetch
    loader=fetch('net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar','d0c5a082e07410aaff9de7ab196aa6b4236002870f9ba3ad5c1260fcce5110ad');classes=work/'gate';classes.mkdir();subprocess.run([str(a.jdk/'bin/javac'),'--release','8','-proc:none','-cp',str(loader),'-d',str(classes),str(HERE/'VersionGate.java')],check=True)
    report=combine(base,ports,(classes/'au/magg/tabbuso/bootstrap/VersionGate.class').read_bytes(),out);(out.parent.parent/'og60-build-manifest.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report,indent=2),flush=True)
if __name__=='__main__':main()

import hashlib,json,os,re,shutil,subprocess,sys,zipfile
from pathlib import Path
from validate import validate

BASE_SHA='0aa8df18da4ab8cbd44b0138419e67ca17d3d70c997ee78df4b11cc0021c582c'
HEAD='c3a059ebe907d2b08241ad441fd264363a5a10f4'
VERSION='1.3.0-test.34'
HERE=Path(__file__).resolve().parent

def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest()
def run(*args,**kw): return subprocess.run([str(x) for x in args],check=True,**kw)
def need(test,message):
    if not test: raise RuntimeError(message)
def asm_classpath(prism):
    roots=[prism/'libraries/org/ow2/asm',Path.home()/'.gradle/caches/modules-2/files-2.1/org.ow2.asm']
    groups={}
    for root in roots:
        for name in ('asm','asm-commons','asm-tree'):
            for p in (root/name).glob('**/'+name+'-*.jar'):
                m=re.fullmatch(re.escape(name)+r'-(\d+(?:\.\d+)+)\.jar',p.name)
                if m: groups.setdefault(m[1],{}).setdefault(name,p)
    valid=[v for v,g in groups.items() if len(g)==3 and tuple(map(int,v.split('.')))>=(9,5)]
    need(valid,'No complete ASM >=9.5 core/commons/tree set in Prism or Gradle caches')
    v=max(valid,key=lambda v:tuple(map(int,v.split('.'))))
    print('ASM',v,*(str(p) for p in groups[v].values()),flush=True)
    return os.pathsep.join(str(p) for p in groups[v].values())


NAMES={'TabCommandConfig','TabRenderBenchmark','TabVisualState','TabPreparedText','Java8Collections'}

def build(repo,prism,work,baseline):
    need(sha(baseline)==BASE_SHA,'Stage41 candidate SHA mismatch')
    sources=json.loads((HERE/'source-hashes.json').read_text())
    for name,rows in sources.items():
        need(len(rows)==(14 if name=='Java8Collections' else 49),'Source count mismatch '+name)
        for row in rows:need(sha(repo/row['path'])==row['sha256'],'Source changed '+row['path'])
    jdk=Path(os.environ.get('TABBUSO_JDK25','/usr/lib/jvm/java-25-openjdk'))
    javac=jdk/'bin/javac';java=jdk/'bin/java'
    compiler=subprocess.check_output([javac,'-version'],stderr=subprocess.STDOUT,text=True).strip()
    need(re.match(r'javac 25(?:[.\s]|$)',compiler),compiler)
    cp=asm_classpath(prism)
    tools=work/'tool-classes';core=work/'core-classes';tools.mkdir();core.mkdir()
    source_dir=HERE/'core' if (HERE/'core').is_dir() else HERE.parent/'core'
    run(javac,'--release','8','-d',core,*[source_dir/(n+'.java') for n in sorted(NAMES)])
    run(javac,'--release','25','-cp',cp,'-d',tools,HERE/'Relocate42.java',HERE/'Parity42.java')
    command=[java,'-cp',str(tools)+os.pathsep+cp,'Relocate42']
    intermediate=work/'relocated.jar';candidate=work/('Tabbuso-'+VERSION+'.jar')
    with (work/'relocation.txt').open('w') as f:run(*command,'production',baseline,intermediate,core,stdout=f)
    with zipfile.ZipFile(intermediate) as z,zipfile.ZipFile(candidate,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as out:
        for n in z.namelist():out.writestr(n,z.read(n))
    pattern=re.compile(r'au/magg/tabbuso/(?:v\d+(?:_\d+)*/)?(?:'+ '|'.join(sorted(NAMES))+r')(?:\$[^/]+)?\.class')
    with zipfile.ZipFile(baseline) as old,zipfile.ZipFile(candidate) as new:
        old_names=set(old.namelist());new_names=set(new.namelist())
        removed=old_names-new_names;added=new_names-old_names
        expected_removed={n for n in old_names if pattern.fullmatch(n)}
        need(len(expected_removed)==455 and removed==expected_removed,'Unexpected removed classes')
        expected_added={p.relative_to(core).as_posix() for p in core.rglob('*.class')}
        need(len(expected_added)==10 and added==expected_added and all(n.startswith('au/magg/tabbuso/core/') and int.from_bytes(new.read(n)[6:8],'big')==52 for n in added),'Unexpected added classes')
        need(all(new.read(n)==(core/n).read_bytes() for n in added),'Shared core bytes differ from compiler output')
        changed=[n for n in old_names&new_names if old.read(n)!=new.read(n)]
        need(all(n=='fabric.mod.json' or (n.endswith('.class') and old.read(n)[6:8]==new.read(n)[6:8]) for n in changed),'Unexpected changed entry')
        oldmeta=json.loads(old.read('fabric.mod.json'));newmeta=json.loads(new.read('fabric.mod.json'));oldmeta['version']=VERSION
        need(oldmeta==newmeta,'Unexpected metadata changes')
        versions=[v[1:] for v in newmeta['depends']['minecraft']];need(len(versions)==49,'Invalid matrix')
    links=validate(candidate)
    need(candidate.stat().st_size<baseline.stat().st_size,'Candidate did not shrink')
    report={'stage':42,'version':VERSION,'compiler':compiler,'baseline_sha256':BASE_SHA,'candidate_sha256':sha(candidate),'baseline_bytes':baseline.stat().st_size,'candidate_bytes':candidate.stat().st_size,'classes_removed':len(removed),'core_classes_added':len(added),'changed_entries':len(changed),'core_member_checks':links,'versions':versions,'status':'built'}
    mp=work/'stage42-manifest.json';mp.write_text(json.dumps(report,indent=2)+'\n')
    with (work/'parity.txt').open('w') as f:run(java,'-cp',tools,'Parity42',baseline,candidate,stdout=f,stderr=subprocess.STDOUT)
    summary=(work/'parity.txt').read_text().splitlines()[-1]
    need(summary=='PARITY_CHECKS=5390','Unexpected parity summary '+summary)
    report.update(status='parity_pass',parity_checks=5390);mp.write_text(json.dumps(report,indent=2)+'\n')
    print(summary,flush=True)
    print('Candidate bytes:',candidate.stat().st_size,'SHA256:',sha(candidate),'core linkage checks:',links,flush=True)
    return candidate,versions,command,core

if __name__=='__main__':build(*map(Path,sys.argv[1:5]))

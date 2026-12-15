import hashlib,json,os,re,shutil,subprocess,sys,zipfile
from pathlib import Path

BASE_SHA='5b570adc3936398fd2d76a629ea02f83aeb0ae75ab2f66635d26364c28dbebc3'
HEAD='c3a059ebe907d2b08241ad441fd264363a5a10f4'
VERSION='1.3.0-test.32'
NAMES={'TabLayout','TabBackdrop','TabOpenState','TabDecorationClock','TabProfile'}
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

def build(repo,prism,work,baseline):
    need(sha(baseline)==BASE_SHA,'Baseline SHA mismatch')
    sources=json.loads((HERE/'sources.json').read_text())
    for name,rows in sources.items():
        need(len(rows)==49,name+' source count')
        for row in rows: need(sha(repo/row['path'])==row['sha256'],'Source changed: '+row['path'])
    jdk=Path(os.environ.get('TABBUSO_JDK25','/usr/lib/jvm/java-25-openjdk'))
    javac=jdk/'bin/javac'; java=jdk/'bin/java'
    version=subprocess.check_output([javac,'-version'],stderr=subprocess.STDOUT,text=True).strip()
    need(re.match(r'javac 25(?:[.\s]|$)',version),version)
    print('Compiler:',version,flush=True)
    cp=asm_classpath(prism)
    core=work/'core-classes'; tools=work/'tool-classes'; core.mkdir();tools.mkdir()
    run(javac,'--release','8','-d',core,*[HERE/'core'/(name+'.java') for name in sorted(NAMES)])
    run(javac,'--release','25','-cp',cp,'-d',tools,HERE/'Relocate.java',HERE/'Parity.java')
    intermediate=work/'relocated.jar'; candidate=work/('Tabbuso-'+VERSION+'.jar')
    with (work/'relocation.txt').open('w') as f: run(java,'-cp',str(tools)+os.pathsep+cp,'Relocate',baseline,intermediate,core,stdout=f)
    print((work/'relocation.txt').read_text().splitlines()[-1],flush=True)
    with zipfile.ZipFile(intermediate) as z,zipfile.ZipFile(candidate,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as out:
        for n in z.namelist(): out.writestr(n,z.read(n))
    def is_old(n): return bool(re.fullmatch(r'au/magg/tabbuso/(?:v\d+(?:_\d+)*/)?(?:'+ '|'.join(sorted(NAMES))+r')(?:\$[^/]+)?\.class',n))
    with zipfile.ZipFile(baseline) as old,zipfile.ZipFile(candidate) as new:
        old_names=set(old.namelist()); new_names=set(new.namelist())
        removed=old_names-new_names; added=new_names-old_names
        need(len(removed)==294 and all(is_old(n) for n in removed),'Unexpected removed entries')
        need(len(added)==6 and all(n.startswith('au/magg/tabbuso/core/') for n in added),'Unexpected new entries')
        need(new.testzip() is None and len(new_names)==len(new.namelist()),'Invalid candidate ZIP')
        need(all(int.from_bytes(new.read(n)[6:8],'big')==52 for n in added),'Invalid shared bytecode target')
        changed=[n for n in old_names & new_names if old.read(n)!=new.read(n)]
        need(all(n.endswith('.class') or n=='fabric.mod.json' for n in changed),'Unexpected changed resource')
        for n in changed:
            if n.endswith('.class'):
                need(old.read(n)[6:8]==new.read(n)[6:8],'Changed class major '+n)
                need(not re.search(rb'au/magg/tabbuso/(?:v\d+(?:_\d+)*/)?(?:TabLayout|TabBackdrop|TabOpenState|TabDecorationClock|TabProfile)(?=[;$\x00]|$)',new.read(n)),'Potential dangling core reference '+n)
        oldmeta=json.loads(old.read('fabric.mod.json')); newmeta=json.loads(new.read('fabric.mod.json'))
        oldmeta['version']=VERSION; need(oldmeta==newmeta,'Metadata changed beyond version')
        versions=[v[1:] for v in newmeta['depends']['minecraft']];need(len(versions)==49,'Version matrix changed')
        report={'stage':40,'version':VERSION,'compiler':version,'baseline_sha256':BASE_SHA,'candidate_sha256':sha(candidate),'baseline_bytes':baseline.stat().st_size,'candidate_bytes':candidate.stat().st_size,'classes_removed':len(removed),'core_classes':len(added),'changed_entries':len(changed),'source_copies_identical':245,'canonical_source_files':5,'versions':versions,'status':'built'}
    need(candidate.stat().st_size<baseline.stat().st_size,'Candidate did not shrink')
    (work/'stage40-manifest.json').write_text(json.dumps(report,indent=2)+'\n')
    with (work/'parity.txt').open('w') as f:run(java,'-XX:-OmitStackTraceInFastThrow','-cp',tools,'Parity',baseline,candidate,','.join(versions),stdout=f)
    print((work/'parity.txt').read_text().splitlines()[-1],flush=True)
    report['status']='parity_pass'; (work/'stage40-manifest.json').write_text(json.dumps(report,indent=2)+'\n')
    print('Candidate bytes:',candidate.stat().st_size,'SHA256:',sha(candidate),flush=True)
    return candidate,versions

if __name__=='__main__':build(*map(Path,sys.argv[1:5]))

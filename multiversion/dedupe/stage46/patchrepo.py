import json,hashlib,shutil,subprocess,os,sys,zipfile
from pathlib import Path
from build46 import need,sha,VERSION,BASE

def entries(p):
    with zipfile.ZipFile(p) as z:return {n:hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist()}
def replace(s,a,b):
    need(s.count(a)==1,'Unexpected repository build source: '+a[:80]);return s.replace(a,b)
def apply(repo,work,here,candidate,jdk):
    dedup=repo/'multiversion/dedupe';folder=dedup/'stage46'
    patches={};original={}
    previous=repo/'build/libs/Tabbuso-1.3.0-test.37.jar';previous_bytes=previous.read_bytes() if previous.is_file() and sha(previous)==BASE else None
    def edit(p,s):original[p]=p.read_bytes() if p.exists() else None;patches[p]=s.encode() if isinstance(s,str) else s
    def committed(p):return subprocess.check_output(['git','-C',str(repo),'show','HEAD:'+str(p.relative_to(repo))]).decode()
    for n in ['Extract46.java','Adaptive46.java','PreviewTest46.java','build46.py','validate.py','build43.py','render46.py','test.py','matrix.json','stage.py','patchrepo.py']:
        edit(folder/n,(here/n).read_bytes())
    edit(folder/'benchmarks.json',(work/'all-benchmarks.json').read_bytes())
    edit(dedup/'core/TabSamplePreview.java',(here/'core/TabSamplePreview.java').read_bytes())
    p=dedup/'repository-build.py';s=committed(p)
    s=replace(s,"DEDUP/'stage45/Extract45.java']","DEDUP/'stage45/Extract45.java',DEDUP/'stage46/Extract46.java']")
    s=replace(s,"        final=folder/'final.jar';repack(out,final,(2026,12,15,14,9,6));need(entries(final)==entries(out),'Final repack changed content')", "        baseline=out;folder=work/'stage46';folder.mkdir();compiled=folder/'core';compiled.mkdir();raw=folder/'raw.jar';out=folder/'out.jar'\n        run(javac,'--release','8','-cp',baseline,'-d',compiled,core/'TabSamplePreview.java')\n        tool('Extract46',baseline,raw);m=load('46','build46');links,_=m.assemble(baseline,raw,compiled,out);check('46',out)\n        tests=folder/'tests';tests.mkdir();run(javac,'--release','8','-cp',out,'-d',tests,DEDUP/'stage46/PreviewTest46.java');run(java,'-Xverify:all','-cp',os.pathsep.join((str(tests),str(out))),'PreviewTest46')\n        final=folder/'final.jar';repack(out,final);need(entries(final)==entries(out),'Final repack changed content')")
    s=replace(s,"meta['version']=='1.3.0-test.37'","meta['version']=='1.3.0-test.38'");s=replace(s,"==683,'Unexpected class count'","==685,'Unexpected class count'");s=replace(s,"'original_stage45_sha256':'0c9f2814dcc2b11199b3c8a35571982ec1adb514f5036cf4c72a4ef5c518586a','original_stage45_archive_identical':sha(a.output)=='0c9f2814dcc2b11199b3c8a35571982ec1adb514f5036cf4c72a4ef5c518586a'","'original_stage46_sha256':'84fc0d1d2802877e75c75b1529e14bfa6c647977d6765152a211f44940a5b039','original_stage46_archive_identical':sha(a.output)=='84fc0d1d2802877e75c75b1529e14bfa6c647977d6765152a211f44940a5b039'");edit(p,s)
    p=dedup/'build-inputs/checkpoint-entries.json';d=json.loads(committed(p));need('46' not in d,'Stage46 already checkpointed');d['46']=entries(candidate);edit(p,json.dumps(d,indent=2)+'\n')
    for p in (repo/'gradle.properties',repo/'build-universal.gradle'):
        edit(p,replace(committed(p),'1.3.0-test.37',VERSION))
    p=dedup/'BUILD.md';edit(p,committed(p)+'\nStage 46 adds the shared offline configuration preview and adaptive benchmark preparation. The universal build verifies every Stage 46 class/resource fingerprint and emits test.38. The renderer seed remains pinned; this is not a complete source-only build.\n')
    changes=subprocess.check_output(['git','-C',str(repo),'status','--porcelain=v1','-z','--untracked-files=all']).decode().split('\0')
    dirty=set()
    for item in filter(None,changes):
        need(item[:2] in (' M','??'),'Unexpected staged or renamed file '+item);dirty.add(repo/item[3:])
    need(not dirty or (dirty<=set(patches) and all(p.is_file() and p.read_bytes()==patches[p] for p in patches)),'Working tree contains unexpected changes; refusing to patch')
    retry=bool(dirty)
    try:
        for p,b in patches.items():p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(b)
        env=os.environ.copy();env.update(JAVA_HOME=str(jdk),PATH=str(jdk/'bin')+os.pathsep+env['PATH'],TABBUSO_USE_UV='1')
        with (work/'repository-build.log').open('w') as log:
            subprocess.run(['bash','./gradlew','--no-daemon','clean','build'],cwd=repo,env=env,stdout=log,stderr=subprocess.STDOUT,check=True)
        built=repo/'build/libs'/('Tabbuso-'+VERSION+'.jar');need(entries(built)==entries(candidate),'Repository build entry mismatch');need(sha(built)==sha(candidate),'Repository build SHA mismatch')
    except BaseException:
        for p,b in original.items():
            if b is None:p.unlink(missing_ok=True)
            else:p.write_bytes(b)
        if not retry and folder.exists() and not any(folder.iterdir()):folder.rmdir()
        (repo/'build/libs'/ ('Tabbuso-'+VERSION+'.jar')).unlink(missing_ok=True)
        if previous_bytes is not None:previous.parent.mkdir(parents=True,exist_ok=True);previous.write_bytes(previous_bytes)
        raise
    return built

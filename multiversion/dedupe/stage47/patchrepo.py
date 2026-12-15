import json,hashlib,shutil,subprocess,os,sys,zipfile
from pathlib import Path
from build47 import need,sha,VERSION,BASE,entries

def replace(s,a,b):
    need(s.count(a)==1,'Unexpected repository build source: '+a[:80]);return s.replace(a,b)

def prior_check(repo,here):
    expected=json.loads((here/'prior-files.json').read_text())
    status=subprocess.check_output(['git','-C',str(repo),'status','--porcelain=v1','-z','--untracked-files=all']).decode().split('\0')
    actual={}
    for item in filter(None,status):
        need(item[:2] in (' M','??'),'Unexpected staged or renamed file '+item);p=repo/item[3:];need(p.is_file() and not p.is_symlink(),'Unexpected path '+str(p));actual[item[3:]]=sha(p)
    need(actual==expected,'Stage 46 working tree differs: '+str(sorted(set(actual)^set(expected)))+'; mismatches: '+str([n for n in expected.keys()&actual.keys() if expected[n]!=actual[n]]))

def apply(repo,work,here,candidate,jdk):
    prior_check(repo,here)
    dedup=repo/'multiversion/dedupe';folder=dedup/'stage47';need(not folder.exists(),'Stage47 directory already exists')
    patches={};original={}
    previous=repo/'build/libs/Tabbuso-1.3.0-test.38.jar';need(previous.is_file() and sha(previous)==BASE,'Missing verified repository output');previous_bytes=previous.read_bytes()
    def edit(p,s):original[p]=p.read_bytes() if p.exists() else None;patches[p]=s.encode() if isinstance(s,str) else s
    for n in ['Extract47.java','LayoutTest47.java','build47.py','validate.py','build43.py','render46.py','test.py','matrix.json','stage.py','patchrepo.py','benchmarks.json','prior-files.json']:
        edit(folder/n,(here/n).read_bytes())
    for p in (here/'fixtures').rglob('*.java'):edit(folder/p.relative_to(here),p.read_bytes())
    for p in (here/'core').glob('*.java'):edit(dedup/'core'/p.name,p.read_bytes())
    p=dedup/'repository-build.py';s=p.read_text()
    s=replace(s,"DEDUP/'stage46/Extract46.java']","DEDUP/'stage46/Extract46.java',DEDUP/'stage47/Extract47.java']")
    s=replace(s,"        final=folder/'final.jar';repack(out,final);need(entries(final)==entries(out),'Final repack changed content')", "        baseline=out;folder=work/'stage47';folder.mkdir();compiled=folder/'core';compiled.mkdir();raw=folder/'raw.jar';out=folder/'out.jar'\n        run(javac,'--release','8','-cp',baseline,'-d',compiled,core/'TabRendererLayout.java',core/'TabRendererState.java')\n        tool('Extract47',baseline,raw);m=load('47','build47');links,_=m.assemble(baseline,raw,compiled,out);check('47',out)\n        tests=folder/'tests';tests.mkdir();fixtures=folder/'fixtures';fixtures.mkdir();run(javac,'--release','8','-d',fixtures,*sorted((DEDUP/'stage47/fixtures').rglob('*.java')))\n        run(javac,'--release','8','-cp',out,'-d',tests,DEDUP/'stage47/LayoutTest47.java');run(java,'-Xverify:all','-cp',os.pathsep.join((str(tests),str(out))),'LayoutTest47',baseline,fixtures)\n        final=folder/'final.jar';repack(out,final);need(entries(final)==entries(out),'Final repack changed content')")
    s=replace(s,"meta['version']=='1.3.0-test.38'","meta['version']=='1.3.0-test.39'");s=replace(s,"==685,'Unexpected class count'","==616,'Unexpected class count'")
    h=sha(candidate);s=replace(s,"'original_stage46_sha256':'84fc0d1d2802877e75c75b1529e14bfa6c647977d6765152a211f44940a5b039','original_stage46_archive_identical':sha(a.output)=='84fc0d1d2802877e75c75b1529e14bfa6c647977d6765152a211f44940a5b039'",f"'original_stage47_sha256':'{h}','original_stage47_archive_identical':sha(a.output)=='{h}'")
    edit(p,s)
    p=dedup/'build-inputs/checkpoint-entries.json';d=json.loads(p.read_text());need('47' not in d,'Stage47 already checkpointed');d['47']=entries(candidate);edit(p,json.dumps(d,indent=2)+'\n')
    for p in (repo/'gradle.properties',repo/'build-universal.gradle'):edit(p,replace(p.read_text(),'1.3.0-test.38',VERSION))
    p=dedup/'BUILD.md';edit(p,p.read_text()+'\nStage 47 shares renderer layout calculations and visual-state carriers while preserving legacy and modern hash semantics. The universal build validates Stage 47 entry fingerprints and emits test.39. The pinned renderer seed remains required.\n')
    try:
        for p,b in patches.items():p.parent.mkdir(parents=True,exist_ok=True);p.write_bytes(b)
        env=os.environ.copy();env.update(JAVA_HOME=str(jdk),PATH=str(jdk/'bin')+os.pathsep+env['PATH'],TABBUSO_USE_UV='1')
        with (work/'repository-build.log').open('w') as log:subprocess.run(['bash','./gradlew','--no-daemon','clean','build'],cwd=repo,env=env,stdout=log,stderr=subprocess.STDOUT,check=True)
        built=repo/'build/libs'/('Tabbuso-'+VERSION+'.jar');need(entries(built)==entries(candidate),'Repository build entry mismatch');need(sha(built)==sha(candidate),'Repository build SHA mismatch')
    except BaseException:
        for p,b in original.items():
            if b is None:p.unlink(missing_ok=True)
            else:p.write_bytes(b)
        if folder.exists():shutil.rmtree(folder)
        (repo/'build/libs'/('Tabbuso-'+VERSION+'.jar')).unlink(missing_ok=True)
        previous.parent.mkdir(parents=True,exist_ok=True);previous.write_bytes(previous_bytes)
        raise
    return built

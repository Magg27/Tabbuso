import os,sys,json,shutil,subprocess,zipfile,tempfile,hashlib,re
from pathlib import Path
from build47 import need,sha,BASE,VERSION,assemble
from build43 import check_refs
from validate import validate
from patchrepo import apply,prior_check
HERE=Path(__file__).resolve().parent
repo,prism,work=map(lambda x:Path(x).resolve(),sys.argv[1:4]);HEAD='44860cb87e21a6975e1c5599395990d52047ffb9'
report={'stage':47,'status':'preflight','git_head':HEAD,'committed':False,'pushed':False,'installed':False};mp=work/'stage47-manifest.json'
def save():mp.write_text(json.dumps(report,indent=2)+'\n')
def git(*args):return subprocess.check_output(['git','-C',str(repo),*args],text=True).strip()
def preflight():
    need(git('branch','--show-current')=='dedupe' and git('rev-parse','HEAD')==HEAD,'Unexpected branch or checkpoint')
    need(git('rev-parse','multiversion')=='c3a059ebe907d2b08241ad441fd264363a5a10f4','Unexpected multiversion ref')
    prior_check(repo,HERE)
def metadata(p):
    try:
        with zipfile.ZipFile(p) as z:return json.loads(z.read('fabric.mod.json'))
    except (OSError,ValueError,KeyError,zipfile.BadZipFile):return {}
def running(game):
    for p in Path('/proc').iterdir():
        if not p.name.isdigit():continue
        try:
            if p.stat().st_uid==os.getuid() and (p/'exe').resolve(strict=True).name in ('java','javaw'):
                cwd=(p/'cwd').resolve(strict=True)
                if cwd==game or game in cwd.parents:return True
        except OSError:pass
    return False
def atomic(p,data):
    fd,tmp=tempfile.mkstemp(dir=p.parent,prefix='.tabbuso-stage47-')
    try:
        with os.fdopen(fd,'wb') as f:f.write(data)
        os.replace(tmp,p)
    finally:Path(tmp).unlink(missing_ok=True)
def install_all(candidate,registry):
    plans=[];backup_root=prism/'tabbuso-backups';backup_root.mkdir(exist_ok=True);backup=Path(tempfile.mkdtemp(prefix='stage47-install-',dir=backup_root));already=0
    for row in registry['instances']:
        v=row['version'];folder=Path(row['directory']).resolve(strict=True);need(folder.parent==(prism/'instances').resolve() and folder.name==row['id']=='Tabbuso-'+v,'Unexpected instance '+v)
        marker=json.loads((folder/'.tabbuso-test.json').read_text());need(marker['id']==folder.name and marker['version']==v,'Wrong marker');pack=json.loads((folder/'mmc-pack.json').read_text());need(any(c['uid']=='net.minecraft' and c['version']==v for c in pack['components']),'Wrong Minecraft version')
        raw_game,={p for p in (folder/'minecraft',folder/'.minecraft') if p.is_dir()};need(not raw_game.is_symlink(),'Symlinked game directory');game=raw_game.resolve();mods=game/'mods';need(game.parent==folder and mods.is_dir() and not mods.is_symlink() and not running(game) and not (game/'.tabbench-auto-run').exists(),'Unsafe instance '+v)
        active=[p for p in mods.glob('*.jar') if metadata(p).get('id')=='tabbuso'];need(len(active)==1 and not active[0].is_symlink() and sha(active[0]) in {BASE,sha(candidate)},'Unexpected installed Tabbuso '+v)
        new=mods/candidate.name
        if active[0]==new and sha(new)==sha(candidate):already+=1;continue
        need(not new.exists(),'Conflicting candidate '+v);old=active[0];saved=backup/v/old.name;saved.parent.mkdir();shutil.copy2(old,saved);need(sha(saved)==sha(old),'Backup failure');plans.append((game,old,new,saved))
    report['install_backup']=str(backup);save();done=[];data=candidate.read_bytes()
    try:
        for game,old,new,saved in plans:
            need(not running(game) and sha(old)==sha(saved) and not new.exists(),'Instance changed during installation');done.append((game,old,new,saved));atomic(new,data);need(sha(new)==sha(candidate),'Installed SHA mismatch');old.unlink()
    except BaseException:
        for game,old,new,saved in reversed(done):
            if running(game):print('Cannot restore live instance',game,'backup',saved,flush=True);continue
            new.unlink(missing_ok=True);atomic(old,saved.read_bytes())
        raise
    report['installed']=True;report['installed_versions']=len(plans)+already;save();print('Installed verified development candidate in',len(plans)+already,'dedicated Prism instances',flush=True)
try:
    save();preflight();cache=Path.home()/'.cache/tabbuso/dedupe';registry=json.loads((prism/'tabbuso-test-matrix.json').read_text());need(registry['format']==1 and len(registry['instances'])==49 and len({r['version'] for r in registry['instances']})==49,'Invalid test registry')
    baseline=repo/'build/libs/Tabbuso-1.3.0-test.38.jar';need(baseline.is_file() and sha(baseline)==BASE,'Missing exact Stage46 output')
    baseline_copy=work/'baseline.jar';shutil.copy2(baseline,baseline_copy)
    jdk=Path(os.environ.get('TABBUSO_JDK25','/usr/lib/jvm/java-25-openjdk'));javac=jdk/'bin/javac';java=jdk/'bin/java';compiler=subprocess.check_output([javac,'-version'],stderr=subprocess.STDOUT,text=True).strip();need(re.match(r'javac 25(?:[.\s]|$)',compiler),'JDK25 required: '+compiler)
    jars=[]
    for name in ('asm','asm-commons','asm-tree'):
        root=Path.home()/'.gradle/caches/modules-2/files-2.1/org.ow2.asm'/name/'9.10.1';matches=sorted(root.glob('*/'+name+'-9.10.1.jar'));need(matches,'Missing Gradle ASM 9.10.1 '+name);jars.append(matches[0])
    cp=os.pathsep.join(map(str,jars));tools=work/'tools';core=work/'core';tests=work/'tests';fixtures=work/'fixtures'
    for p in (tools,core,tests,fixtures):p.mkdir()
    subprocess.run([javac,'--release','25','-cp',cp,'-d',tools,HERE/'Extract47.java'],check=True)
    subprocess.run([javac,'--release','8','-cp',baseline_copy,'-d',core,*sorted((HERE/'core').glob('*.java'))],check=True)
    raw=work/'relocated.jar';subprocess.run([java,'-cp',str(tools)+os.pathsep+cp,'Extract47',baseline_copy,raw],check=True)
    candidate=work/('Tabbuso-'+VERSION+'.jar');links,changed=assemble(baseline_copy,raw,core,candidate)
    subprocess.run([javac,'--release','8','-d',fixtures,*sorted((HERE/'fixtures').rglob('*.java'))],check=True)
    subprocess.run([javac,'--release','8','-cp',candidate,'-d',tests,HERE/'LayoutTest47.java'],check=True)
    checks=subprocess.check_output([java,'-Xverify:all','-cp',str(tests)+os.pathsep+str(candidate),'LayoutTest47',baseline_copy,fixtures],text=True);print(checks,flush=True);need('LAYOUT_CASES=2430' in checks and 'STATE_CASES=1040' in checks,'Parity counts differ')
    report.update(status='built',compiler=compiler,baseline_sha256=BASE,candidate_sha256=sha(candidate),candidate_bytes=candidate.stat().st_size,changed_renderers=len(changed),removed_classes=78,added_classes=9,shared_member_checks=links,layout_cases=2430,state_cases=1040);save();print(json.dumps(report,indent=2),flush=True)
    spec=json.loads((HERE/'benchmarks.json').read_text());matrix=json.loads((HERE/'matrix.json').read_text());need(len(spec)==49 and set(spec)=={r['version'] for r in registry['instances']} and len(matrix)==16,'Unexpected benchmark matrix')
    with zipfile.ZipFile(baseline_copy) as old,zipfile.ZipFile(candidate) as new:gone={n:None for n in set(old.namelist())-set(new.namelist())}
    for v,row in spec.items():
        h=row['sha256'];bench=cache/'benchmarks'/h/'benchmark.jar';need(bench.is_file() and sha(bench)==h,'Missing verified benchmark '+v);check_refs(candidate,bench,gone);validate(candidate,bench)
        if v in matrix:
            folder=work/v;folder.mkdir();shutil.copy2(bench,folder/'benchmark.jar')
        row['path']=str(bench)
    (work/'all-benchmarks.json').write_text(json.dumps(spec,indent=2)+'\n');(work/'selected-benchmarks.json').write_text(json.dumps({v:spec[v] for v in matrix},indent=2)+'\n');report['status']='testing';save()
    durable=cache/sha(candidate)/candidate.name;durable.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(candidate,durable);report['candidate_cache']=str(durable);save()
    rc=subprocess.run([sys.executable,str(HERE/'test.py'),str(work),str(prism)]).returncode;need(rc==0,'Regression failed; inspect combined report');need('Passed rendering regression: 16/16' in (work/'render-opengl-combined.txt').read_text(),'Missing complete regression summary')
    report.update(status='runtime_pass',verified_versions=16,verified_cases=768,actual_gui_smoke_verified=False);save();preflight()
    built=apply(repo,work,HERE,candidate,jdk);report.update(status='repository_build_pass',repository_build_sha256=sha(built),repository_output=str(built));save()
    install_all(built,registry);report.update(status='passed',source_only=False);save();print(json.dumps(report,indent=2),flush=True)
except BaseException as e:
    report['error']=str(e);save();raise

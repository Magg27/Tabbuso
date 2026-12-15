import os,sys,json,shutil,subprocess,zipfile,tempfile,hashlib,re
from pathlib import Path
from build46 import need,sha,BASE,VERSION,assemble
from build43 import check_refs
from validate import validate
from patchrepo import apply
HERE=Path(__file__).resolve().parent
repo,prism,work=map(lambda x:Path(x).resolve(),sys.argv[1:4]);HEAD='44860cb87e21a6975e1c5599395990d52047ffb9';SEED='5b570adc3936398fd2d76a629ea02f83aeb0ae75ab2f66635d26364c28dbebc3'
report={'stage':46,'status':'preflight','git_head':HEAD,'committed':False,'pushed':False,'installed':False};mp=work/'stage46-manifest.json'
def save():mp.write_text(json.dumps(report,indent=2)+'\n')
def git(*args):return subprocess.check_output(['git','-C',str(repo),*args],text=True).strip()
def preflight():
    need(git('branch','--show-current')=='dedupe' and git('rev-parse','HEAD')==HEAD,'Unexpected branch or checkpoint');need(not git('status','--porcelain','--untracked-files=all'),'Working tree must be clean');need(git('rev-parse','multiversion')=='c3a059ebe907d2b08241ad441fd264363a5a10f4','Unexpected multiversion ref')
def pinned(paths,h):
    for p in paths:
        if p.is_file() and sha(p)==h:return p
    raise RuntimeError('Missing pinned artifact '+h+' '+str(paths))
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
    fd,tmp=tempfile.mkstemp(dir=p.parent,prefix='.tabbuso-stage46-')
    try:
        with os.fdopen(fd,'wb') as f:f.write(data)
        os.replace(tmp,p)
    finally:Path(tmp).unlink(missing_ok=True)
def install_all(candidate,registry):
    plans=[];backup=Path(tempfile.mkdtemp(prefix='stage46-install-',dir=prism/'tabbuso-backups'))
    for row in registry['instances']:
        v=row['version'];folder=Path(row['directory']).resolve(strict=True);need(folder.parent==(prism/'instances').resolve() and folder.name==row['id']=='Tabbuso-'+v,'Unexpected instance '+v)
        marker=json.loads((folder/'.tabbuso-test.json').read_text());need(marker['id']==folder.name and marker['version']==v,'Wrong marker');pack=json.loads((folder/'mmc-pack.json').read_text());need(any(c['uid']=='net.minecraft' and c['version']==v for c in pack['components']),'Wrong Minecraft version')
        game,={p.resolve() for p in (folder/'minecraft',folder/'.minecraft') if p.is_dir()};mods=game/'mods';need(game.parent==folder and mods.is_dir() and not mods.is_symlink() and not running(game) and not (game/'.tabbench-auto-run').exists(),'Unsafe instance '+v)
        active=[p for p in mods.glob('*.jar') if metadata(p).get('id')=='tabbuso'];need(len(active)==1 and not active[0].is_symlink() and sha(active[0]) in {SEED,BASE},'Unexpected installed Tabbuso '+v)
        new=mods/candidate.name;need(not new.exists(),'Candidate already installed '+v);old=active[0];saved=backup/v/old.name;saved.parent.mkdir();shutil.copy2(old,saved);need(sha(saved)==sha(old),'Backup failure');plans.append((game,old,new,saved))
    report['install_backup']=str(backup);save();done=[];data=candidate.read_bytes()
    try:
        for game,old,new,saved in plans:
            need(not running(game) and sha(old)==sha(saved) and not new.exists(),'Instance changed during installation');done.append((game,old,new,saved));atomic(new,data);need(sha(new)==sha(candidate),'Installed SHA mismatch');old.unlink()
    except BaseException:
        for game,old,new,saved in reversed(done):
            if running(game):print('Cannot restore live instance',game,'backup',saved,flush=True);continue
            new.unlink(missing_ok=True);atomic(old,saved.read_bytes())
        raise
    report['installed']=True;report['installed_versions']=len(plans);save();print('Installed verified development candidate in',len(plans),'dedicated Prism instances',flush=True)
try:
    save();preflight();cache=Path.home()/'.cache/tabbuso/dedupe';backup=Path.home()/'.local/share/tabbuso/checkpoints/stage44-469dd6b6c4d3';registry=json.loads((prism/'tabbuso-test-matrix.json').read_text());need(registry['format']==1 and len(registry['instances'])==49 and len({r['version'] for r in registry['instances']})==49,'Invalid test registry')
    name='Tabbuso-1.3.0-test.37.jar';baseline=pinned([repo/'build/libs'/name,cache/BASE/name],BASE)
    jdk=Path(os.environ.get('TABBUSO_JDK25','/usr/lib/jvm/java-25-openjdk'));javac=jdk/'bin/javac';java=jdk/'bin/java';compiler=subprocess.check_output([javac,'-version'],stderr=subprocess.STDOUT,text=True).strip();need(re.match(r'javac 25(?:[.\s]|$)',compiler),'JDK25 required: '+compiler)
    jars=[]
    for name in ('asm','asm-commons','asm-tree'):
        root=Path.home()/'.gradle/caches/modules-2/files-2.1/org.ow2.asm'/name/'9.10.1';matches=sorted(root.glob('*/'+name+'-9.10.1.jar'));need(matches,'Missing Gradle ASM 9.10.1 '+name);jars.append(matches[0])
    cp=os.pathsep.join(map(str,jars));tools=work/'tools';core=work/'core';tests=work/'tests';tools.mkdir();core.mkdir();tests.mkdir()
    subprocess.run([javac,'--release','25','-cp',cp,'-d',tools,HERE/'Extract46.java',HERE/'Adaptive46.java'],check=True)
    command=[java,'-cp',str(tools)+os.pathsep+cp];subprocess.run([javac,'--release','8','-cp',baseline,'-d',core,HERE/'core/TabSamplePreview.java'],check=True)
    raw=work/'relocated.jar';subprocess.run([*command,'Extract46',baseline,raw],check=True);candidate=work/('Tabbuso-'+VERSION+'.jar');links,changed=assemble(baseline,raw,core,candidate)
    subprocess.run([javac,'--release','8','-cp',candidate,'-d',tests,HERE/'PreviewTest46.java'],check=True);subprocess.run([java,'-Xverify:all','-cp',str(tests)+os.pathsep+str(candidate),'PreviewTest46'],check=True)
    report.update(status='built',compiler=compiler,baseline_sha256=BASE,candidate_sha256=sha(candidate),candidate_bytes=candidate.stat().st_size,changed_classes=len(changed),shared_member_checks=links,preview_cases=1152);save();print(json.dumps(report,indent=2),flush=True)
    spec=json.loads((HERE/'benchmarks.json').read_text());matrix=json.loads((HERE/'matrix.json').read_text());need(len(spec)==49 and set(spec)=={r['version'] for r in registry['instances']} and len(matrix)==16,'Unexpected benchmark matrix');timings={}
    for v,row in spec.items():
        h=row['sha256'];old=pinned([cache/'benchmarks'/h/'benchmark.jar',backup/'benchmarks'/h/'benchmark.jar'],h);folder=work/v;folder.mkdir();bench=folder/'benchmark.jar'
        if row['exact_stage38']:shutil.copy2(old,bench);status='EXISTING ADAPTIVE'
        else:
            status=subprocess.check_output([*command,'Adaptive46',old,bench],text=True).strip();need(status.startswith(('ADAPTIVE:','UNCHANGED:')),'Unexpected timing report')
        check_refs(candidate,bench,{});validate(candidate,bench);nh=sha(bench);cached=cache/'benchmarks'/nh/'benchmark.jar';cached.parent.mkdir(parents=True,exist_ok=True)
        if not cached.exists():shutil.copy2(bench,cached)
        need(sha(cached)==nh,'Benchmark cache mismatch');row.update(sha256=nh,path=str(cached),bytes=bench.stat().st_size,stage46_timing=status,stage46_input_sha256=h);timings[v]=status;print(v,status,flush=True)
    (work/'all-benchmarks.json').write_text(json.dumps(spec,indent=2)+'\n');(work/'selected-benchmarks.json').write_text(json.dumps({v:spec[v] for v in matrix},indent=2)+'\n');report['benchmark_timing']=timings;report['status']='testing';save()
    durable=cache/sha(candidate)/candidate.name;durable.parent.mkdir(parents=True,exist_ok=True);shutil.copy2(candidate,durable);report['candidate_cache']=str(durable);save()
    rc=subprocess.run([sys.executable,str(HERE/'test.py'),str(work),str(prism)]).returncode;need(rc==0,'Regression failed; inspect combined report');need('Passed rendering regression: 16/16' in (work/'render-opengl-combined.txt').read_text(),'Missing complete regression summary')
    report.update(status='runtime_pass',verified_versions=16,verified_cases=768,actual_gui_smoke_verified=False);save();preflight()
    built=apply(repo,work,HERE,candidate,jdk);report.update(status='repository_build_pass',repository_build_sha256=sha(built),repository_output=str(built));save()
    install_all(built,registry);report.update(status='passed',source_only=False,commit_created=False);save();print(json.dumps(report,indent=2),flush=True)
except BaseException as e:
    report['error']=str(e);save();raise

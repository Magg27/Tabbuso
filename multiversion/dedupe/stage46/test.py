import datetime, hashlib, json, os, re, shutil, signal, subprocess, sys, tempfile, zipfile, io, urllib.request, urllib.parse
from pathlib import Path
work,root=map(Path,sys.argv[1:]); root=root.resolve()
spec=json.loads((work/'selected-benchmarks.json').read_text()); targets=list(spec)
versions=[v for v in targets if (work/v/'benchmark.jar').is_file()]
print('Ready to test:', versions, '| blocked:', [v for v in targets if v not in versions],flush=True)
if not versions: raise SystemExit('No compiled candidates; send bundle')
rows=json.loads((root/'tabbuso-test-matrix.json').read_text())['instances']
rows=[r for r in rows if r['version'] in versions]; assert len(rows)==len(targets)==16 and set(r['version'] for r in rows)==set(versions)

def metadata(p):
    try:
        with zipfile.ZipFile(p) as z: return json.loads(z.read('fabric.mod.json'))
    except (OSError,ValueError,KeyError,zipfile.BadZipFile): return {}

def running(game):
    for p in Path('/proc').iterdir():
        if not p.name.isdigit(): continue
        try:
            if p.stat().st_uid==os.getuid() and (p/'exe').resolve(strict=True).name in ('java','javaw') and ((p/'cwd').resolve(strict=True)==game or game in (p/'cwd').resolve(strict=True).parents): return True
        except OSError: pass
    return False

def atomic(p,data):
    fd,tmp=tempfile.mkstemp(dir=p.parent,prefix='.tabbuso-native-')
    try:
        with os.fdopen(fd,'wb') as f:f.write(data)
        os.replace(tmp,p)
    finally: Path(tmp).unlink(missing_ok=True)

def notify(title,message):
    try: subprocess.run(['notify-send','-a','Tabbuso',title,message],timeout=5,check=False)
    except (OSError,subprocess.TimeoutExpired): pass

backup_root=root/'tabbuso-backups'; backup_root.mkdir(exist_ok=True)
backup=Path(tempfile.mkdtemp(prefix='1.3.0-stage46-core-',dir=backup_root)); print('Backup:',backup,flush=True)
plans=[]; hashes={}
for row in rows:
    v=row['version']; folder=Path(row['directory']).resolve(strict=True)
    assert folder.parent==(root/'instances').resolve() and folder.name=='Tabbuso-'+v
    marker=json.loads((folder/'.tabbuso-test.json').read_text()); assert marker['id']==folder.name==row['id'] and marker['version']==v
    pack=json.loads((folder/'mmc-pack.json').read_text()); assert any(c['uid']=='net.minecraft' and c['version']==v for c in pack['components'])
    game,={p.resolve() for p in (folder/'minecraft',folder/'.minecraft') if p.is_dir()}; assert game.parent==folder and not running(game)
    mods=game/'mods'; save=game/'saves'/('TabbusoBenchmark-'+v); token=game/'.tabbench-world-v1'; activation=game/'.tabbench-auto-run'
    assert not any(p.is_symlink() for p in (mods,save.parent,save,token,activation)) and not activation.exists()
    marker_bytes=(v+'\n').encode()
    if token.exists(): assert token.is_file() and token.read_bytes()==marker_bytes
    if save.exists():
        assert token.is_file() and save.is_dir() and not any(p.is_symlink() for p in save.rglob('*'))
        if not (save/'level.dat').is_file(): assert v=='1.18.2', 'Incomplete benchmark world'
    active=[p for p in mods.glob('*.jar') if metadata(p).get('id')=='tabbuso']; assert len(active)==1 and (metadata(active[0])['version'],hashlib.sha256(active[0].read_bytes()).hexdigest()) in {('1.3.0-test.31','5b570adc3936398fd2d76a629ea02f83aeb0ae75ab2f66635d26364c28dbebc3'),('1.3.0-test.37','0c9f2814dcc2b11199b3c8a35571982ec1adb514f5036cf4c72a4ef5c518586a')} and not active[0].is_symlink()
    assert not any(metadata(p).get('id') in ('tablistbenchmark','vulkanmod') for p in mods.glob('*.jar')), 'Remove existing benchmark/VulkanMod from dedicated test instance first'
    tab=work/'Tabbuso-1.3.0-test.38.jar'; bench=work/v/'benchmark.jar'; assert '='+v in metadata(tab)['depends']['minecraft'] and metadata(bench)['depends']['minecraft']=='='+v and metadata(bench)['version']==spec[v]['benchmark']
    hashes[v]=hashlib.sha256(tab.read_bytes()).hexdigest()
    compiled=spec[v]
    assert hashlib.sha256(bench.read_bytes()).hexdigest()==compiled['sha256']
    td=mods/'Tabbuso-1.3.0-test.38.jar'; bd=mods/'TabListBenchmark-universal-test.jar'; assert not td.exists() and not bd.exists()
    saved=backup/v; saved.mkdir(); shutil.copy2(active[0],saved/active[0].name)
    options=game/'options.txt'; assert not options.is_symlink()
    options_before=options.read_bytes() if options.exists() else None
    if options_before is not None: (saved/'options.txt').write_bytes(options_before)
    else: (saved/'options-was-absent').touch()
    vm=mods/'VulkanMod-tabbuso-test.jar'; assert not vm.exists()
    plans.append(dict(v=v,game=game,save=save,old=active[0],backup=saved/active[0].name,tab=tab,bench=bench,td=td,bd=bd,activation=activation,token=token,marker=marker_bytes,options=options,options_before=options_before,vm=vm))
manifest=work/'candidate-hashes.json'; manifest.write_text(json.dumps(hashes,indent=2)+'\n')
env=os.environ.copy(); env.setdefault('TABBUSO_TEST_BACKGROUND','0'); env['TABBUSO_NATIVE_MANIFEST']=str(manifest); env['TABBUSO_PRISM_ROOT']=str(root)
installed=[]; status=1; pass_results={}; skipped={}; vm_installed=[]

def run_pass(backend, selected):
    if not selected: return 1
    if any(running(t['game']) for t in plans): raise RuntimeError('Test client still running; refusing to switch backend')
    suffix='combined'
    report=work/('render-'+backend+'-'+suffix+'.txt'); env['TABBUSO_EXPECT_BACKEND']=backend
    runner=work/'payload'/'render46.py'
    env['TABBUSO_STRICT_VERSIONS']=','.join(v for v in selected if spec[v]['exact_stage38'])
    print('Starting backend:',backend,'versions:',selected,flush=True)
    notify('Tabbuso '+backend+' regression started',f'{len(selected)} queued versions, 30 FPS cap')
    proc=subprocess.Popen([sys.executable,str(runner),'--versions',*selected,'--jobs',os.environ.get('TABBUSO_STAGE46_JOBS','8'),'--timeout','900','--output',str(report)],env=env,start_new_session=True)
    try: rc=proc.wait()
    except KeyboardInterrupt:
        proc.send_signal(signal.SIGINT)
        try: proc.wait(timeout=45)
        except (KeyboardInterrupt,subprocess.TimeoutExpired): proc.terminate(); proc.wait(timeout=10)
        rc=130
    pass_results[backend+'-'+suffix]=rc
    print('Runtime report:',report,'exit:',rc,flush=True)
    return rc

try:
    for t in plans:
        installed.append(t)
        if t['save'].exists() and not (t['save']/'level.dat').is_file():
            assert t['v']=='1.18.2' and not running(t['game'])
            target=t['backup'].parent/'incomplete-benchmark-world'; shutil.move(str(t['save']),str(target)); print('Incomplete dedicated benchmark world preserved at',target,flush=True)
        if not t['token'].exists(): atomic(t['token'],t['marker'])
        t['old'].unlink(); atomic(t['td'],t['tab'].read_bytes()); atomic(t['bd'],t['bench'].read_bytes()); atomic(t['activation'],t['marker'])
    legacy=[v for v in versions if spec[v]['exact_stage38']]
    older=[v for v in versions if not spec[v]['exact_stage38']]
    rc=run_pass('opengl',versions)
    status=0 if rc==0 and versions==targets else (130 if rc==130 else 1)
finally:
    for t in installed:
        if running(t['game']):
            print('Test client still running; candidate retained to avoid changing live mods:',t['game'], 'Original backed up:',t['backup'],flush=True); status=1; continue
        if t in vm_installed: t['vm'].unlink(missing_ok=True)
        t['activation'].unlink(missing_ok=True); t['td'].unlink(missing_ok=True); t['bd'].unlink(missing_ok=True); atomic(t['old'],t['backup'].read_bytes())
        if t['options_before'] is None: t['options'].unlink(missing_ok=True)
        else: atomic(t['options'],t['options_before'])
    (work/'backend-matrix.json').write_text(json.dumps({'compiled':versions,'compile_blocked':[v for v in targets if v not in versions],'pass_exit_codes':pass_results,'vulkanmod_skipped':skipped},indent=2)+'\n')
    notify('Tabbuso regression finished' if status==0 else 'Tabbuso regression needs review', 'See terminal and diagnostic bundle')
    print('Backend pass results:',pass_results,'VulkanMod skipped:',skipped,flush=True)
sys.exit(status)

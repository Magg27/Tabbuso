import json, os, shutil, signal, subprocess, sys, tempfile, zipfile
from pathlib import Path
work,root=map(Path,sys.argv[1:]); root=root.resolve()
versions=['1.14','1.17','1.18','1.21.11']
rows=json.loads((root/'tabbuso-test-matrix.json').read_text())['instances']
assert len(rows)==49
rows=[r for r in rows if r['version'] in versions]
assert [r['version'] for r in rows]==versions

def meta(p):
    try:
        with zipfile.ZipFile(p) as z: return json.loads(z.read('fabric.mod.json'))
    except (OSError,ValueError,KeyError,zipfile.BadZipFile): return {}

def running(game):
    for p in Path('/proc').iterdir():
        if not p.name.isdigit(): continue
        try:
            if p.stat().st_uid!=os.getuid() or (p/'exe').resolve(strict=True).name not in ('java','javaw'): continue
            cwd=(p/'cwd').resolve(strict=True)
            if cwd==game or game in cwd.parents: return True
        except OSError: pass
    return False

def atomic(path,data):
    fd,name=tempfile.mkstemp(prefix='.tabbuso-',dir=path.parent)
    try:
        with os.fdopen(fd,'wb') as f: f.write(data)
        os.replace(name,path)
    finally: Path(name).unlink(missing_ok=True)

backup=Path(tempfile.mkdtemp(prefix='1.3.0-universal-smoke-',dir=root/'tabbuso-backups'))
plans=[]; installed=[]
jar=work/'Tabbuso-1.3.0-test.7.jar'
for row in rows:
    v=row['version']; folder=Path(row['directory']).resolve(strict=True)
    assert folder.parent==(root/'instances').resolve() and folder.name=='Tabbuso-'+v==row['id']
    marker=json.loads((folder/'.tabbuso-test.json').read_text()); assert marker['version']==v and marker['id']==row['id']
    pack=json.loads((folder/'mmc-pack.json').read_text()); assert any(c['uid']=='net.minecraft' and c['version']==v for c in pack['components'])
    game,={p.resolve() for p in (folder/'minecraft',folder/'.minecraft') if p.is_dir()}; assert game.parent==folder and not running(game)
    mods=game/'mods'; assert mods.is_dir() and not mods.is_symlink()
    old,=[p for p in mods.glob('*.jar') if meta(p).get('id')=='tabbuso']; assert meta(old)['version']=='1.3.0-test.2' and not old.is_symlink()
    assert not any(meta(p).get('id') in ('tablistbenchmark','vulkanmod') for p in mods.glob('*.jar'))
    dest=mods/jar.name; assert not dest.exists()
    options=game/'options.txt'; assert not options.is_symlink()
    saved=backup/v; saved.mkdir(); shutil.copy2(old,saved/old.name)
    before=options.read_bytes() if options.exists() else None
    if before is not None: (saved/'options.txt').write_bytes(before)
    plans.append((game,old,saved/old.name,dest,options,before))
rc=1
try:
    for plan in plans:
        game,old,saved,dest,options,before=plan; installed.append(plan)
        old.unlink(); atomic(dest,jar.read_bytes())
    env=os.environ.copy(); env['TABBUSO_PRISM_ROOT']=str(root)
    proc=subprocess.Popen([sys.executable,str(work/'project/multiversion/auto-test.py'),'--versions',*versions,'--jobs','4','--dwell','2','--output',str(work/'render-bootstrap-smoke.txt')],env=env,start_new_session=True)
    try: rc=proc.wait()
    except KeyboardInterrupt:
        proc.send_signal(signal.SIGINT)
        try: proc.wait(timeout=45)
        except (KeyboardInterrupt,subprocess.TimeoutExpired): proc.terminate(); proc.wait(timeout=10)
        rc=130
finally:
    for game,old,saved,dest,options,before in installed:
        if running(game):
            print('Client still running; original JAR backed up at',saved,flush=True); rc=1; continue
        dest.unlink(missing_ok=True); atomic(old,saved.read_bytes())
        if before is None: options.unlink(missing_ok=True)
        else: atomic(options,before)
sys.exit(rc)

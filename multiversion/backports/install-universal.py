import hashlib,json,os,shutil,sys,tempfile,zipfile
from pathlib import Path
root=Path(sys.argv[1]).resolve(); jar=Path(sys.argv[2]).resolve(strict=True)
rows=json.loads((root/'tabbuso-test-matrix.json').read_text())['instances']
assert len(rows)==49

def meta(p):
    try:
        with zipfile.ZipFile(p) as z: return json.loads(z.read('fabric.mod.json'))
    except (OSError,ValueError,KeyError,zipfile.BadZipFile): return {}

plans=[]; seen=set()
for r in rows:
    folder=Path(r['directory']).resolve(strict=True)
    marker=json.loads((folder/'.tabbuso-test.json').read_text())
    assert marker['version']==r['version'] and marker['id']==r['id'] and folder.name==r['id']
    assert folder.parent==(root/'instances').resolve(), f'Unexpected instance path: {folder}'
    pack=json.loads((folder/'mmc-pack.json').read_text())
    assert any(c['uid']=='net.minecraft' and c['version']==r['version'] for c in pack['components'])
    existing={x.resolve() for x in [folder/'minecraft',folder/'.minecraft'] if x.is_dir()}
    assert len(existing)==1, f'Ambiguous or missing game directory: {folder}'
    game=existing.pop()
    assert game.parent==folder
    mods=game/'mods'
    assert mods.is_dir() and mods.resolve()==mods and mods not in seen
    seen.add(mods)
    old=[p for p in mods.iterdir() if p.is_file() and p.name.endswith(('.jar','.jar.disabled')) and meta(p).get('id')=='tabbuso']
    assert len(old)==1 and meta(old[0])['version']=='1.3.0-test.7' and hashlib.sha256(old[0].read_bytes()).hexdigest()=='2f4fb8e2f6bd47fb96dadcbee0361fa071e1cc73064c4ecec9c1927244e2415e' and old[0].suffix=='.jar' and all(not p.is_symlink() for p in old)
    dest=mods/jar.name
    assert not dest.exists() or dest in old
    plans.append((r['id'],mods,old,dest))
for proc in Path('/proc').iterdir():
    if not proc.name.isdigit(): continue
    try:
        if proc.stat().st_uid!=os.getuid(): continue
        if 'java' not in (proc/'exe').resolve(strict=True).name: continue
        cwd=(proc/'cwd').resolve(strict=True)
    except OSError: continue
    if any(cwd==m.parent or m.parent in cwd.parents for m in seen): raise SystemExit(f'Game PID {proc.name} still running')
parent=root/'tabbuso-backups'; parent.mkdir(exist_ok=True)
backup=Path(tempfile.mkdtemp(prefix='1.3.0-stage14-',dir=parent))
moved=[]; installed=[]; staged=[]
try:
    for ident,mods,old,dest in plans:
        fd,tmp=tempfile.mkstemp(prefix='.tabbuso-',dir=mods); os.close(fd); tmp=Path(tmp); staged.append(tmp)
        shutil.copyfile(jar,tmp)
        assert hashlib.sha256(tmp.read_bytes()).digest()==hashlib.sha256(jar.read_bytes()).digest()
        sub=backup/ident; sub.mkdir()
        for p in old:
            target=sub/p.name; os.replace(p,target); moved.append((p,target))
        os.replace(tmp,dest); installed.append(dest)
        print('Installed:',ident,dest.name)
except BaseException:
    for p in reversed(installed): p.unlink(missing_ok=True)
    for orig,bak in reversed(moved): os.replace(bak,orig)
    raise
finally:
    for p in staged: p.unlink(missing_ok=True)
print('Backup directory:',backup)
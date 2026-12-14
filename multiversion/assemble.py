import argparse, hashlib, json, os, re, shutil, struct, subprocess, tempfile, zipfile
from pathlib import Path
p=argparse.ArgumentParser()
p.add_argument('baseline',type=Path)
p.add_argument('output',type=Path)
p.add_argument('--prism',type=Path,required=True)
p.add_argument('--native-dir',type=Path,required=True)
a=p.parse_args()
root=a.prism.resolve()
registry=json.loads((root/'tabbuso-test-matrix.json').read_text())
assert registry['format']==1
rows=registry['instances']
versions=[r['version'] for r in rows]
assert len(versions)==49 and len(set(versions))==49 and versions[0]=='1.14' and versions[-1]=='26.4'
libs=root/'libraries'
loader=rows[0]['loader']
loaderjar=libs/f'net/fabricmc/fabric-loader/{loader}/fabric-loader-{loader}.jar'
def select(pattern):
    paths=sorted(libs.glob(pattern),key=lambda p:tuple(int(n) for n in re.findall(r'\d+',p.parent.name)))
    if not paths: raise SystemExit(f'Missing downloaded library: {pattern}')
    return paths[-1]
cp=[loaderjar,select('net/fabricmc/sponge-mixin/*/sponge-mixin-*.jar'),select('org/ow2/asm/asm-tree/*/asm-tree-*.jar'),select('org/ow2/asm/asm/*/asm-*.jar'),libs/'org/apache/logging/log4j/log4j-api/2.17.1/log4j-api-2.17.1.jar']
assert all(x.is_file() for x in cp)
source=Path(__file__).resolve().parent/'src'
with tempfile.TemporaryDirectory(prefix='tabbuso-assemble-') as work:
    classes=Path(work)/'classes'
    classes.mkdir()
    subprocess.run(['javac','--release','8','-proc:none','-cp',os.pathsep.join(map(str,cp)),'-d',str(classes),*map(str,sorted(source.rglob('*.java')))],check=True)
    with zipfile.ZipFile(a.baseline) as z:
        assert z.testzip() is None
        entries={n:z.read(n) for n in z.namelist() if not n.endswith('/')}
    m=json.loads(entries['fabric.mod.json'])
    assert m['id']=='tabbuso' and m['version']=='1.3.0-test.2'
    assert m['entrypoints']['client']==['au.magg.tabbuso.TabbusoClient']
    assert m['mixins']==['tabbuso.mixins.json'] and not m.get('accessWidener') and not m.get('jars')
    cfg=json.loads(entries['tabbuso.mixins.json'])
    assert cfg['package']=='au.magg.tabbuso.mixin' and cfg['compatibilityLevel']=='JAVA_21' and not cfg.get('plugin')
    assert not cfg.get('server') and not cfg.get('mixins')
    selected=cfg.pop('client')
    assert len(selected)==7 and all(isinstance(s,str) for s in selected)
    for s in selected: assert 'au/magg/tabbuso/mixin/'+s+'.class' in entries
    cfg['compatibilityLevel']='JAVA_8'
    cfg['plugin']='au.magg.tabbuso.bootstrap.MixinSelector'
    m['version']='1.3.0-test.7'
    m['description']='Experimental multi-version renderer for 1.21.11 and 26.x; other versions are startup-only.'
    m['entrypoints']={'client':['au.magg.tabbuso.bootstrap.ClientBootstrap']}
    m['depends']['minecraft']=['='+v for v in versions]
    m['depends']['java']='>=8'
    m['depends']['fabricloader']='>=0.20.1'
    entries['fabric.mod.json']=(json.dumps(m,indent=2)+'\n').encode()
    entries['tabbuso.mixins.json']=(json.dumps(cfg,indent=2)+'\n').encode()
    entries['tabbuso-baseline-mixins.txt']=('\n'.join(selected)+'\n').encode()
    for f in classes.rglob('*.class'):
        n=f.relative_to(classes).as_posix()
        assert n not in entries
        data=f.read_bytes()
        assert struct.unpack('>H',data[6:8])[0]==52
        entries[n]=data
    assert struct.unpack('>H',entries['au/magg/tabbuso/TabbusoClient.class'][6:8])[0]==65
    for v in ("26.1","26.1.1","26.1.2","26.2","26.3","26.4"):
        ns="v"+v.replace(".","_")
        with zipfile.ZipFile(a.native_dir/v/'tabbuso.jar') as z:
            assert z.testzip() is None
            native_meta=json.loads(z.read('fabric.mod.json'))
            native_cfg=json.loads(z.read('tabbuso.mixins.json'))
            assert native_meta['id']=='tabbuso' and native_meta['depends']['minecraft']=='='+v
            assert native_cfg['package']=='au.magg.tabbuso.mixin.'+ns
            selected=[ns+'.'+x for x in native_cfg['client']]
            for name in z.namelist():
                if name.endswith('.class'):
                    assert name.startswith(('au/magg/tabbuso/'+ns+'/', 'au/magg/tabbuso/mixin/'+ns+'/')) and name not in entries, name
                    data=z.read(name); assert struct.unpack('>H',data[6:8])[0]==65
                    entries[name]=data
                elif name.startswith('assets/') and not name.endswith('/'):
                    assert entries.get(name)==z.read(name), 'Native resource differs: '+name
            for x in selected: assert 'au/magg/tabbuso/mixin/'+x.replace('.','/')+'.class' in entries
            assert 'au/magg/tabbuso/'+ns+'/TabbusoClient.class' in entries
            entries['tabbuso-native-'+v+'-mixins.txt']=('\n'.join(selected)+'\n').encode()
    assert not any(n.endswith(('.so','.dll','.dylib')) or 'TabDirtyRegion' in n for n in entries)
    a.output.parent.mkdir(parents=True,exist_ok=True)
    temp=Path(work)/a.output.name
    with zipfile.ZipFile(temp,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as z:
        for n,b in sorted(entries.items()): z.writestr(n,b)
    with zipfile.ZipFile(temp) as z: assert z.testzip() is None
    shutil.copyfile(temp,a.output)
print(f'Universal experiment: {a.output}, {a.output.stat().st_size} bytes, SHA256={hashlib.sha256(a.output.read_bytes()).hexdigest()}')
print('All 49 versions: version-gated startup; 1.21.11 and six 26.x versions: renderer candidates.')

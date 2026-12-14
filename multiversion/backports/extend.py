import hashlib,json,os,re,struct,subprocess,sys,tempfile,zipfile
from pathlib import Path
base,out,work,prism=map(Path,sys.argv[1:]); source=Path(__file__).resolve().parent
versions=['1.21.6','1.21.7','1.21.8','1.21.9','1.21.10']
assert hashlib.sha256(base.read_bytes()).hexdigest()=='2f4fb8e2f6bd47fb96dadcbee0361fa071e1cc73064c4ecec9c1927244e2415e', 'Unexpected Stage 9 base JAR'
with zipfile.ZipFile(base) as z:
    assert z.testzip() is None
    entries={n:z.read(n) for n in z.namelist() if not n.endswith('/')}
meta=json.loads(entries['fabric.mod.json']); assert meta['version']=='1.3.0-test.7' and meta['id']=='tabbuso'
registry=json.loads((prism/'tabbuso-test-matrix.json').read_text()); rows=registry['instances']; assert len(rows)==49
libs=prism/'libraries'; loader=rows[0]['loader']
def select(pattern):
    return sorted(libs.glob(pattern),key=lambda p:tuple(int(n) for n in re.findall(r'\d+',p.parent.name)))[-1]
cp=[libs/f'net/fabricmc/fabric-loader/{loader}/fabric-loader-{loader}.jar',select('net/fabricmc/sponge-mixin/*/sponge-mixin-*.jar'),select('org/ow2/asm/asm-tree/*/asm-tree-*.jar'),select('org/ow2/asm/asm/*/asm-*.jar'),libs/'org/apache/logging/log4j/log4j-api/2.17.1/log4j-api-2.17.1.jar']
assert all(x.is_file() for x in cp)
with tempfile.TemporaryDirectory(prefix='tabbuso-bootstrap-') as tmp:
    classes=Path(tmp); subprocess.run(['javac','--release','8','-proc:none','-cp',os.pathsep.join(map(str,cp)),'-d',str(classes),*map(str,sorted((source/'bootstrap').glob('*.java')))],check=True)
    for f in classes.rglob('*.class'):
        n=f.relative_to(classes).as_posix(); assert n in entries and n.startswith('au/magg/tabbuso/bootstrap/')
        b=f.read_bytes(); assert struct.unpack('>H',b[6:8])[0]==52; entries[n]=b
for v in versions:
    ns='v'+v.replace('.','_')
    with zipfile.ZipFile(work/v/'tabbuso.jar') as z:
        assert z.testzip() is None
        m=json.loads(z.read('fabric.mod.json')); cfg=json.loads(z.read('tabbuso.mixins.json'))
        assert m['id']=='tabbuso' and m['version']=='1.3.0-test.10' and m['depends']['minecraft']=='='+v
        assert m['entrypoints']['client']==['au.magg.tabbuso.'+ns+'.TabbusoClient'] and not m.get('jars') and not m.get('accessWidener')
        assert cfg['package']=='au.magg.tabbuso.mixin.'+ns and not cfg.get('plugin') and not cfg.get('refmap') and not cfg.get('mixins') and not cfg.get('server')
        for n in z.namelist():
            if n.endswith('.class'):
                assert n.startswith(('au/magg/tabbuso/'+ns+'/', 'au/magg/tabbuso/mixin/'+ns+'/')) and n not in entries,n
                b=z.read(n); assert struct.unpack('>H',b[6:8])[0]==65; entries[n]=b
            elif n.startswith('assets/') and not n.endswith('/'):
                assert entries.get(n)==z.read(n),n
            elif n.endswith('refmap.json'): raise SystemExit('Unexpected refmap: '+n)
        for x in cfg['client']: assert 'au/magg/tabbuso/mixin/'+ns+'/'+x.replace('.','/')+'.class' in entries
        assert 'au/magg/tabbuso/'+ns+'/TabbusoClient.class' in entries
        entries['tabbuso-backport-'+v+'-mixins.txt']=('\n'.join(ns+'.'+x for x in cfg['client'])+'\n').encode()
meta['version']='1.3.0-test.10'; meta['description']='Experimental universal renderer for Minecraft 1.21.6–1.21.11 and 26.x; older versions are startup-only.'
entries['fabric.mod.json']=(json.dumps(meta,indent=2)+'\n').encode()
with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
    for n,b in sorted(entries.items()): z.writestr(n,b)
with zipfile.ZipFile(out) as z: assert z.testzip() is None
print(f'Universal candidate: {out} | {out.stat().st_size} bytes | SHA256={hashlib.sha256(out.read_bytes()).hexdigest()}',flush=True)

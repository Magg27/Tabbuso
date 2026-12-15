import hashlib,json,zipfile
from pathlib import Path
from validate import validate,parse
from build43 import check_refs
BASE='84fc0d1d2802877e75c75b1529e14bfa6c647977d6765152a211f44940a5b039'
VERSION='1.3.0-test.39'
def need(b,m):
    if not b:raise RuntimeError(m)
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def entries(p):
    with zipfile.ZipFile(p) as z:return {n:hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist()}
def assemble(baseline,raw,compiled,out):
    need(sha(baseline)==BASE,'Stage 46 hash mismatch')
    classes={str(p.relative_to(compiled)):p.read_bytes() for p in compiled.rglob('*.class')}
    expected={'TabRendererLayout','TabRendererLayout$Adapter','TabRendererState'}|{'TabRendererState$'+prefix+t for prefix in ('','Legacy') for t in ('GridGeometry','VisualRow','VisualFrame')}
    need(set(classes)=={'au/magg/tabbuso/core/'+n+'.class' for n in expected},'Unexpected shared classes')
    need(all(b[6:8]==b'\x004' for b in classes.values()),'Invalid shared bytecode target')
    with zipfile.ZipFile(baseline) as old,zipfile.ZipFile(raw) as new,zipfile.ZipFile(out,'w',compression=8,compresslevel=9) as dst:
        gone={n for n in old.namelist() if n.endswith(tuple('/TabRenderer$'+t+'.class' for t in ('GridGeometry','VisualRow','VisualFrame')))}
        need(len(gone)==78 and set(old.namelist())-gone==set(new.namelist()) and not set(classes)&set(new.namelist()),'Unexpected entry inventory')
        changed=[]
        for n in new.namelist():
            b=new.read(n);prior=old.read(n)
            if b!=prior:
                need(n.endswith('/TabRenderer.class') and b[6:8]==prior[6:8],'Unexpected change '+n);changed.append(n)
            if n=='fabric.mod.json':
                meta=json.loads(b);need(meta['version']=='1.3.0-test.38' and len(meta['depends']['minecraft'])==49,'Wrong metadata');meta['version']=VERSION;b=(json.dumps(meta,indent=2)+'\n').encode()
            i=zipfile.ZipInfo(n,(1980,1,1,0,0,0));i.compress_type=8;dst.writestr(i,b,compresslevel=9)
        for n,b in sorted(classes.items()):
            i=zipfile.ZipInfo(n,(1980,1,1,0,0,0));i.compress_type=8;dst.writestr(i,b,compresslevel=9)
    need(len(changed)==26 and out.stat().st_size<baseline.stat().st_size,'Unexpected renderer changes or no saving')
    check_refs(out,out,{n:None for n in gone});links=validate(out)
    return links,changed

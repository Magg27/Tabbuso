import hashlib,json,zipfile,sys,subprocess
from pathlib import Path
from validate import validate
from build43 import check_refs
BASE='0c9f2814dcc2b11199b3c8a35571982ec1adb514f5036cf4c72a4ef5c518586a'
VERSION='1.3.0-test.38'
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def need(ok,msg):
    if not ok:raise RuntimeError(msg)
def assemble(baseline,raw,compiled,out):
    classes={str(p.relative_to(compiled)):p.read_bytes() for p in compiled.rglob('*.class')}
    need(set(classes)=={'au/magg/tabbuso/core/TabSamplePreview.class','au/magg/tabbuso/core/TabSamplePreview$Adapter.class'},'Unexpected preview class inventory')
    need(all(b[6:8]==b'\x004' for b in classes.values()),'Invalid preview bytecode target')
    changed=[]
    with zipfile.ZipFile(baseline) as old,zipfile.ZipFile(raw) as new,zipfile.ZipFile(out,'w',compression=8,compresslevel=9) as dst:
        need(set(old.namelist())==set(new.namelist()) and not set(classes)&set(new.namelist()),'Unexpected relocation entries')
        for n in new.namelist():
            b=new.read(n);prior=old.read(n)
            if b!=prior:
                need(n.endswith('/TabConfigScreen.class') and b[6:8]==prior[6:8],'Unexpected change '+n);changed.append(n)
            if n=='fabric.mod.json':
                meta=json.loads(b);need(meta['version']=='1.3.0-test.37' and len(meta['depends']['minecraft'])==49,'Unexpected input metadata');meta['version']=VERSION;b=(json.dumps(meta,indent=2)+'\n').encode()
            i=zipfile.ZipInfo(n,(1980,1,1,0,0,0));i.compress_type=8;dst.writestr(i,b,compresslevel=9)
        for n,b in sorted(classes.items()):
            i=zipfile.ZipInfo(n,(1980,1,1,0,0,0));i.compress_type=8;dst.writestr(i,b,compresslevel=9)
    need(len(changed)==26,'Expected 26 screens');need(out.stat().st_size<baseline.stat().st_size,'Candidate did not shrink');check_refs(out,out,{});return validate(out),changed

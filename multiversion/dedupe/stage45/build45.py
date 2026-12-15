import hashlib,json,os,subprocess,zipfile
from pathlib import Path
from build43 import need,sha,write,check_refs,asm_classpath
from validate import validate
HERE=Path(__file__).resolve().parent
BASE_SHA='469dd6b6c4d3d5873d737768002dd5e348750ea26965940e900ef7a9f2f6ef4c'
VERSION='1.3.0-test.37'
HEAD='197b9b3a090467dfebbea3175cee3467b48dafcb'
ADDED={'au/magg/tabbuso/core/TabConfigController.class','au/magg/tabbuso/core/TabConfigController$Widgets.class','au/magg/tabbuso/core/TabCommandRegistration.class'}
def assemble(baseline,raw,compiled,candidate,work):
    need(sha(baseline)==BASE_SHA,'Stage44 baseline SHA mismatch')
    classes={str(p.relative_to(compiled)):p.read_bytes() for p in compiled.rglob('*.class')};need(set(classes)==ADDED,'Unexpected shared class set');need(all(b[6:8]==b'\x004' for b in classes.values()),'Non Java8 shared class')
    with zipfile.ZipFile(baseline) as old,zipfile.ZipFile(raw) as z,zipfile.ZipFile(candidate,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as out:
        need(set(old.namelist())==set(z.namelist()) and not set(classes)&set(z.namelist()),'Inventory mismatch');meta=json.loads(z.read('fabric.mod.json'));need(meta['version']=='1.3.0-test.36','Wrong metadata');meta['version']=VERSION
        changed=[]
        for n in z.namelist():
            b=z.read(n);prior=old.read(n)
            if b!=prior:
                need(n.endswith(('/TabConfigScreen.class','/TabClientCommands.class')) and b[6:8]==prior[6:8],'Unexpected changed entry '+n);changed.append(n)
            if n=='fabric.mod.json':b=(json.dumps(meta,indent=2)+'\n').encode()
            out.writestr(n,b)
        for n,b in sorted(classes.items()):out.writestr(n,b)
    need(sum(n.endswith('/TabConfigScreen.class') for n in changed)==26,'Expected 26 screens');need(sum(n.endswith('/TabClientCommands.class') for n in changed)>=25,'Expected command adapters')
    check_refs(candidate,candidate,{});links=validate(candidate);write(work/'changed-classes.json',changed);need(candidate.stat().st_size<baseline.stat().st_size,'Candidate did not shrink')
    return links,changed

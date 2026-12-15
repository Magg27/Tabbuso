import hashlib,json,os,re,subprocess,sys,zipfile
from pathlib import Path
from build43 import asm_classpath,check_refs,need,sha,write,HEAD
from validate import parse,validate
HERE=Path(__file__).resolve().parent
BASE_SHA='3eeec0b18eec870910dd852bacf6690ae1bffd658fd4696b7ddfc962095315d0'
VERSION='1.3.0-test.36'
def build(baseline,candidate,work,command):
    need(sha(baseline)==BASE_SHA,'Stage43 baseline SHA mismatch')
    aliases=json.loads((HERE/'aliases.json').read_text());need(len(aliases)==28 and not set(aliases)&set(aliases.values()),'Invalid aliases')
    pairs=work/'aliases.tsv';pairs.write_text(''.join(f'{a}\t{b}\n' for a,b in sorted(aliases.items())))
    with zipfile.ZipFile(baseline) as z:
        names=set(z.namelist());need(all(a+'.class' in names and b+'.class' in names for a,b in aliases.items()),'Missing class')
        for a,b in aliases.items():need(z.read(a+'.class')[6:8]==z.read(b+'.class')[6:8],'Class major differs '+a)
    fp=dict(line.split('\t') for line in subprocess.check_output([*command,'survey',str(baseline),str(pairs)],text=True).splitlines());need(all(fp[a]==fp[b] for a,b in aliases.items()),'Class equivalence failure')
    raw=work/'relocated.jar';subprocess.run([*command,'rewrite',str(baseline),str(pairs),str(raw),'production'],check=True)
    removed={a+'.class':b+'.class' for a,b in aliases.items()}
    with zipfile.ZipFile(raw) as z,zipfile.ZipFile(baseline) as old,zipfile.ZipFile(candidate,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as out:
        need(set(old.namelist())-set(z.namelist())==set(removed) and set(z.namelist())<=set(old.namelist()),'Unexpected inventory change')
        meta=json.loads(z.read('fabric.mod.json'));need(meta['version']=='1.3.0-test.35','Wrong metadata');meta['version']=VERSION
        versions=[v[1:] for v in meta['depends']['minecraft']];need(len(versions)==49,'Wrong game matrix')
        changed=[]
        for n in z.namelist():
            data=z.read(n)
            if n.endswith('.class'):
                need(data[6:8]==old.read(n)[6:8],'Class major changed '+n)
                if data!=old.read(n):changed.append(n)
            else:need(data==old.read(n),'Unexpected resource change '+n)
            if n=='fabric.mod.json':data=(json.dumps(meta,indent=2)+'\n').encode()
            out.writestr(n,data)
    check_refs(candidate,candidate,removed);links=validate(candidate)
    with zipfile.ZipFile(candidate) as z:
        classes={n[:-6]:parse(z.read(n)) for n in z.namelist() if n.endswith('.class')}
        for n,(_,_,refs,_,_) in classes.items():
            for kind,owner,method,desc in refs:
                if owner not in aliases.values() or n.rsplit('/',1)[0]==owner.rsplit('/',1)[0]:continue
                f=classes[owner][1].get((kind,method,desc))
                if f is not None:need(f&1,'Cross-package non-public target '+n+' '+owner+'.'+method)
    need(candidate.stat().st_size<baseline.stat().st_size,'Candidate did not shrink')
    write(work/'removed-classes.json',removed);write(work/'changed-classes.json',changed)
    return versions,removed,links,pairs,changed

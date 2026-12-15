import hashlib,json,os,re,shutil,subprocess,sys,zipfile
from pathlib import Path
from validate import validate,parse

HERE=Path(__file__).resolve().parent
BASE='au/magg/tabbuso/'
BASE_SHA='9be7b3c991791e43cddc510d96ddd63a578814710ec6e67f65d3dc3e97996a72'
HEAD='c3a059ebe907d2b08241ad441fd264363a5a10f4'
VERSION='1.3.0-test.35'
def sha(p):return hashlib.sha256(p.read_bytes()).hexdigest()
def need(ok,msg):
    if not ok:raise RuntimeError(msg)
def write(p,x):p.write_text(json.dumps(x,indent=2)+'\n')
def asm_classpath(prism):
    groups={}
    for root in [prism/'libraries/org/ow2/asm',Path.home()/'.gradle/caches/modules-2/files-2.1/org.ow2.asm']:
        for name in ('asm','asm-commons','asm-tree'):
            for p in (root/name).glob('**/'+name+'-*.jar'):
                m=re.fullmatch(re.escape(name)+r'-(\d+(?:\.\d+)+)\.jar',p.name)
                if m:groups.setdefault(m[1],{}).setdefault(name,p)
    valid=[v for v,g in groups.items() if len(g)==3 and tuple(map(int,v.split('.')))>=(9,5)]
    need(valid,'No complete ASM >=9.5 set')
    v=max(valid,key=lambda v:tuple(map(int,v.split('.'))))
    return os.pathsep.join(str(p) for p in groups[v].values())
def mapping():
    families=json.loads((HERE/'families.json').read_text());return {v:g[0] for g in families for v in g[1:]}
def build_archive(baseline,candidate,work,command):
    need(sha(baseline)==BASE_SHA,'Stage42 SHA mismatch')
    aliases=mapping();pairs=work/'family-pairs.tsv';pairs.write_text(''.join(f'{k}\t{v}\n' for k,v in aliases.items()))
    with (work/'equivalence.txt').open('w') as f:subprocess.run([*command,'verify',str(baseline),str(pairs)],check=True,stdout=f)
    need((work/'equivalence.txt').read_text().splitlines()[-1]=='EQUIVALENT_CLASSES=559','Unexpected equivalence count')
    removed={};registries={}
    with zipfile.ZipFile(baseline) as z,zipfile.ZipFile(candidate,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as out:
        need(z.testzip() is None,'Bad baseline ZIP')
        names=set(z.namelist());meta=json.loads(z.read('fabric.mod.json'));need(meta['version']=='1.3.0-test.34','Wrong baseline version')
        versions=[v[1:] for v in meta['depends']['minecraft']];need(len(versions)==49,'Wrong version matrix')
        for a,b in aliases.items():
            for n in names:
                if n.endswith('.class') and n!=BASE+a+'/TabbusoClient.class' and (n.startswith(BASE+a+'/') or n.startswith(BASE+'mixin/'+a+'/')):
                    target=n.replace('/'+a+'/','/'+b+'/');need(target in names,'Missing canonical class '+target);removed[n]=target
        need(len(removed)==559,'Unexpected removal set')
        for v in versions:
            a='v'+v.replace('.','_')
            if a not in aliases:continue
            prefix='native' if v.startswith('26.') else 'backport';n=f'tabbuso-{prefix}-{v}-mixins.txt';text=z.read(n).decode();b=aliases[a];lines=text.splitlines();need(lines and all(s.startswith(a+'.') for s in lines),'Unexpected mixin registry '+n)
            target=f'tabbuso-{prefix}-{b[1:].replace("_",".")}-mixins.txt';canonical=z.read(target).decode().splitlines();updated=[b+s[len(a):] for s in lines];need(updated==canonical,'Mixin order differs '+n)
            registries[n]=('\n'.join(updated)+'\n').encode()
        for n in z.namelist():
            if n in removed:continue
            data=z.read(n)
            if n=='fabric.mod.json':meta['version']=VERSION;data=(json.dumps(meta,indent=2)+'\n').encode()
            elif n in registries:data=registries[n]
            out.writestr(n,data)
    with zipfile.ZipFile(baseline) as old,zipfile.ZipFile(candidate) as new:
        need(set(old.namelist())-set(new.namelist())==set(removed),'Removal mismatch')
        need(set(new.namelist())<=set(old.namelist()),'Unexpected additions')
        for n in new.namelist():
            if n not in registries and n!='fabric.mod.json':need(new.read(n)==old.read(n),'Unexpected class/resource change '+n)
        for n in new.namelist():
            if n.endswith('-mixins.txt'):
                for line in new.read(n).decode().splitlines():
                    if line:need(BASE+'mixin/'+line.replace('.','/')+'.class' in new.namelist(),'Missing mixin '+line)
    links=validate(candidate);check_refs(candidate,candidate,removed)
    need(candidate.stat().st_size<baseline.stat().st_size,'Candidate did not shrink')
    write(work/'removed-classes.json',removed)
    return versions,removed,links

def check_refs(production,other,removed):
    with zipfile.ZipFile(production) as z:known={n[:-6] for n in z.namelist() if n.endswith('.class')}
    gone={n[:-6] for n in removed}; dot={n.replace('/','.') for n in gone};pat=re.compile(r'au[/.]magg[/.]tabbuso[/.][A-Za-z0-9_$/.]+')
    with zipfile.ZipFile(other) as z:
        own={n[:-6] for n in z.namelist() if n.endswith('.class')}
        for n in z.namelist():
            if not n.endswith('.class'):continue
            name,_,refs,types,texts=parse(z.read(n));need(name+'.class'==n,'Class identity mismatch '+n)
            for c in types|{r[1] for r in refs}:
                if c.startswith(BASE):need(c in known or c in own,'Dangling reference '+n+' '+c)
            for text in texts:
                for m in pat.findall(text):
                    m=m.rstrip('.')
                    need(m not in gone and m not in dot,'Stale removed class '+n+' '+m)
    return len(known)

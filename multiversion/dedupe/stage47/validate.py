import re,struct,zipfile
from pathlib import Path

NAMES={'TabLayout', 'TabPreparedText', 'AdaptiveLayout', 'TabConfigFile', 'TabCommandConfig', 'TabDirtyPlan', 'TabProfile', 'Java8Collections', 'TabSettings', 'TabVisualState', 'TabCacheBounds', 'TabBackdrop', 'TabDecorationClock', 'TabOpenState', 'TabRenderBenchmark'}
OLD=re.compile(r'au[/.]magg[/.]tabbuso[/.](?:v\d+(?:_\d+)*[/.])?(?:'+ '|'.join(sorted(NAMES))+r')(?=\$|;|[^A-Za-z0-9_/$\.]|$)')
CORE='au/magg/tabbuso/core/'
def need(ok,msg):
    if not ok:raise RuntimeError(msg)

def parse(data):
    pos=8
    def u(n):
        nonlocal pos
        out=int.from_bytes(data[pos:pos+n],'big');pos+=n;return out
    def skip(n):
        nonlocal pos
        pos+=n
    count=u(2);cp=[None]*count;i=1
    while i<count:
        tag=u(1)
        if tag==1:
            size=u(2);v=data[pos:pos+size].decode('utf-8','replace');skip(size);cp[i]=(tag,v)
        elif tag in (3,4):skip(4)
        elif tag in (5,6):skip(8);i+=1
        elif tag in (7,8,16,19,20):cp[i]=(tag,u(2))
        elif tag in (9,10,11,12,17,18):cp[i]=(tag,u(2),u(2))
        elif tag==15:cp[i]=(tag,u(1),u(2))
        else:raise ValueError(f'Invalid constant tag {tag}')
        i+=1
    def utf(i):return cp[i][1]
    def cls(i):return utf(cp[i][1])
    access=u(2);name=cls(u(2));sup=u(2);skip(u(2)*2)
    members={}
    for kind in (9,10):
        for _ in range(u(2)):
            flags=u(2);n=utf(u(2));desc=utf(u(2));members[kind,n,desc]=flags
            for _ in range(u(2)):skip(2);size=u(4);skip(size)
    refs=[]; classes=set(); texts=[]
    for c in cp:
        if not c:continue
        if c[0] in (9,10,11):
            nt=cp[c[2]];refs.append((9 if c[0]==9 else 10,cls(c[1]),utf(nt[1]),utf(nt[2])))
        elif c[0]==7:classes.add(utf(c[1]))
        elif c[0]==1:
            texts.append(c[1]);classes.update(re.findall(r'L(au/magg/tabbuso/[A-Za-z0-9_$/]+)(?=[;<])',c[1]))
    return name,members,refs,classes,texts

def validate(production,other=None):
    def readjar(path):
        with zipfile.ZipFile(path) as z:
            need(z.testzip() is None and len(z.namelist())==len(set(z.namelist())),'Corrupt or duplicate ZIP entries')
            result={}
            for n in z.namelist():
                if n.endswith('.class'):
                    parsed=parse(z.read(n));need(n==parsed[0]+'.class','Class path mismatch: '+n);result[parsed[0]]=parsed
                elif n.endswith(('.json','.txt')):
                    need(not OLD.search(z.read(n).decode('utf-8','replace')),'Old core resource reference: '+n)
            return result
    prod=readjar(production);classes=prod if other is None else readjar(other)
    checks=0
    for name,(_,members,refs,types,texts) in classes.items():
        for s in texts:need(not OLD.search(s),'Old core symbol: '+name+' '+s)
        for c in types:
            if c.startswith(CORE):need(c in prod,'Missing core class: '+name+' '+c)
        for kind,owner,method,desc in refs:
            if not owner.startswith(CORE):continue
            need(owner in prod,'Missing owner: '+owner)
            flags=prod[owner][1].get((kind,method,desc))
            if flags is None:
                if kind==10 and (method,desc) in {('getClass','()Ljava/lang/Class;'),('toString','()Ljava/lang/String;'),('hashCode','()I'),('equals','(Ljava/lang/Object;)Z'),('ordinal','()I'),('name','()Ljava/lang/String;'),('compareTo','(Ljava/lang/Enum;)I'),('getDeclaringClass','()Ljava/lang/Class;'),('size','()I')}:
                    continue
                raise RuntimeError(f'Missing core member: {name} {owner}.{method}{desc}')
            if not name.startswith(CORE):need(flags&1,'Non-public core reference: '+name+' '+owner+'.'+method+desc)
            checks+=1
    return checks

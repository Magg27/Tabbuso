import sys,zipfile,re,collections,subprocess,json
from pathlib import Path
from validate import parse
jar=Path(sys.argv[1]);work=Path(sys.argv[2]);cmd=sys.argv[3:]
base='au/magg/tabbuso/'
with zipfile.ZipFile(jar) as z:
    data={n[:-6]:z.read(n) for n in z.namelist() if n.endswith('.class')}
    sizes={n[:-6]:z.getinfo(n).compress_size for n in z.namelist() if n.endswith('.class')}
parsed={n:parse(b) for n,b in data.items()}
def outer(n):return n.split('$')[0]
def simple(n):return n.rsplit('/',1)[-1]
def pkg(n):return n.rsplit('/',1)[0]
def eligible(n):return bool(re.fullmatch(base+r'(?:v[\d_]+/)?(?:CachedTabText|LegacyGraphics|LegacyWindow|TabCachePose|BetterPingBridge|TabRenderer|TabTextureCache|TabConfigScreen|TabPreviewAccess|TabClientCommands)(?:\$.*)?',n))
groups=collections.defaultdict(list)
for n in data:
    if eligible(n):groups[outer(n)].append(n)
for v in groups.values():v.sort()
partitions=collections.defaultdict(list)
for k,v in groups.items():partitions[tuple(simple(n) for n in v)].append(k)
parts=list(partitions.values())
def mapping(parts):return {n:groups[p[0]][i] for p in parts for k in p for i,n in enumerate(groups[k])}
def write_map(m):
    p=work/'map.tsv';p.write_text(''.join(f'{a}\t{b}\n' for a,b in sorted(m.items())));return p
def refine(parts):
    while True:
        m=mapping(parts);out=subprocess.check_output([*cmd,'survey',str(jar),str(write_map(m))],text=True);fp=dict(line.split('\t') for line in out.splitlines());new=[]
        for p in parts:
            by=collections.defaultdict(list)
            for k in p:by[tuple(fp[n] for n in groups[k])].append(k)
            new.extend(by.values())
        if len(new)==len(parts):return new
        parts=new

def classflags(b):
    i=10;count=int.from_bytes(b[8:10],'big');j=1
    while j<count:
        t=b[i];i+=1
        if t==1:l=int.from_bytes(b[i:i+2],'big');i+=2+l
        elif t in (3,4,9,10,11,12,17,18):i+=4
        elif t in (5,6):i+=8;j+=1
        elif t in (7,8,16,19,20):i+=2
        elif t==15:i+=3
        else:raise ValueError(t)
        j+=1
    return int.from_bytes(b[i:i+2],'big')
flags={n:classflags(b) for n,b in data.items()}

def bad_groups(parts):
    m=mapping(parts);bad=set()
    for name,(_,_,refs,types,_) in parsed.items():
        caller=m.get(name,name)
        if caller!=name:continue
        for owner in types:
            target=m.get(owner,owner)
            if target!=owner and pkg(caller)!=pkg(target) and target in flags and not flags[target]&1:bad.add(outer(owner))
        for kind,owner,method,desc in refs:
            target=m.get(owner,owner)
            if target not in parsed or target==owner or pkg(caller)==pkg(target):continue
            f=parsed[owner][1].get((kind,method,desc))
            if f is None or not f&1:bad.add(outer(owner))
    return bad
parts=refine(parts)
print('raw groups:',[(len(p),simple(p[0]),sum(sizes[n] for k in p[1:] for n in groups[k])) for p in parts if len(p)>1],flush=True)
while True:
    bad=bad_groups(parts)
    if not bad:break
    new=[]
    for p in parts:
        keep=[k for k in p if k not in bad]
        if keep:new.append(keep)
        new.extend([k] for k in p if k in bad)
    if len(new)==len(parts):raise RuntimeError('access validation stalled')
    parts=refine(new)
m={a:b for a,b in mapping(parts).items() if a!=b}
print('safe groups:',[(len(p),simple(p[0]),sum(sizes[n] for k in p[1:] for n in groups[k])) for p in parts if len(p)>1],flush=True)
print('removed',len(m),'compressed savings',sum(sizes[n] for n in m))
(work/'aliases.json').write_text(json.dumps(m,indent=2)+'\n');write_map(m)

import io, hashlib, json, os, re, sys, urllib.request, zipfile
from pathlib import Path

root=Path(__file__).resolve().parent
primitive={'void':'V','boolean':'Z','byte':'B','char':'C','short':'S','int':'I','long':'J','float':'F','double':'D'}

def tiny(path):
    classes={}; members={}
    owner=None
    with path.open() as f:
        assert f.readline().rstrip('\n')=='tiny\t2\t0\tofficial\tintermediary'
        for line in f:
            a=line.rstrip('\n').split('\t')
            if a[0]=='c':
                _,owner,name=a
                classes[owner]=name
                members[owner]=[]
            elif a[:2] in (['','m'],['','f']):
                _,kind,desc,old,new=a
                members[owner].append((kind,desc,old,new))
    return classes,members

def proguard(text):
    named={}; raw=[]
    owner=None
    for line in text.splitlines():
        if not line or line.startswith('#'): continue
        if not line[0].isspace():
            m=re.fullmatch(r'(.+) -> (.+):',line)
            if m is None: raise ValueError('Invalid class mapping: '+line)
            n,o=m.groups(); owner=o.replace('.','/'); named[n]=owner
        else:
            raw.append((owner,line.strip()))
    def desc(name):
        dim=0
        while name.endswith('[]'):
            name=name[:-2]; dim+=1
        return '['*dim+(primitive[name] if name in primitive else 'L'+named.get(name,name.replace('.','/'))+';')
    members={}
    for owner,line in raw:
        line=re.sub(r'^\d+:\d+:','',line)
        line=re.sub(r':\d+(?::\d+)?(?= -> )','',line)
        sig,old=line.rsplit(' -> ',1)
        typ,rest=sig.split(' ',1)
        if '(' in rest:
            name,params=rest[:-1].split('(',1)
            d='('+''.join(desc(p) for p in params.split(',') if p)+')'+desc(typ)
            k='m'
        else: name=rest; d=desc(typ); k='f'
        key=(owner,k,d,old)
        if key in members and members[key]!=name:
            raise ValueError('Conflicting member mapping: '+str(key))
        members[key]=name
    return {o:n.replace('.','/') for n,o in named.items()},members

def remap_desc(desc,classes):
    return re.sub(r'L([^;]+);',lambda m:'L'+classes.get(m[1],m[1])+';',desc)

def bridge(text,base_path,target_path):
    names,member_names=proguard(text)
    bc,bm=tiny(base_path)
    tc,tm=tiny(target_path)
    by_class={i:names.get(o,o if '/' in o else i) for o,i in bc.items()}
    by_member={}
    for o,items in bm.items():
        for kind,desc,old,i in items:
            n=member_names.get((o,kind,desc,old))
            if n is None: continue
            key=(bc[o],kind,remap_desc(desc,bc),i)
            by_member[key]=n
    lines=['tiny\t2\t0\tintermediary\tnamed']
    count=0
    named_classes=set()
    for o,i in sorted(tc.items(),key=lambda x:x[1]):
        n=by_class.get(i,i)
        if n in named_classes: raise ValueError('Duplicate named class '+n)
        named_classes.add(n)
        lines.append('\t'.join(('c',i,n)))
        seen=set()
        for kind,desc,old,inter in tm[o]:
            d=remap_desc(desc,tc)
            name=by_member.get((i,kind,d,inter),inter)
            if (i,kind,d,inter)==('net/minecraft/class_634','m','()Lnet/minecraft/class_2535;','method_2872'):
                name='getConnection'
            key=(kind,d,name)
            if key in seen: raise ValueError('Duplicate member '+str((i,key)))
            seen.add(key)
            lines.append('\t'.join(('',kind,d,inter,name)))
            if name!=inter: count+=1
    return '\n'.join(lines)+'\n',len(named_classes),count

def fetch(url):
    with urllib.request.urlopen(urllib.request.Request(url,headers={'User-Agent':'Tabbuso-Compatibility/1.0'}),timeout=45) as r:
        data=r.read(32*1024*1024+1)
    if len(data)>32*1024*1024: raise ValueError('Mapping response oversized')
    return data

def official():
    manifest=json.loads(fetch('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'))
    row=next(x for x in manifest['versions'] if x['id']=='1.14.4')
    metadata=fetch(row['url'])
    assert hashlib.sha1(metadata).hexdigest()==row['sha1']
    info=json.loads(metadata)['downloads']['client_mappings']
    cache=Path.home()/'.cache/tabbuso/mappings'; cache.mkdir(parents=True,exist_ok=True)
    p=cache/(info['sha1']+'.txt')
    if p.is_file(): data=p.read_bytes()
    else: data=fetch(info['url'])
    assert len(data)==info['size'] and hashlib.sha1(data).hexdigest()==info['sha1']
    p.write_bytes(data)
    return data.decode('utf-8')

def main():
    out=Path(sys.argv[1]); out.mkdir(parents=True,exist_ok=True)
    text=official()
    inputs=out/'intermediary-input'; inputs.mkdir(exist_ok=True)
    pins={'1.14.1': '7eca85eeb51ffa65ff637939566f5996783f4b1420b8cce06067cd2fd9d8fb54', '1.14.2': '33dbeba7ad9d8db4bb84181a91c60fa991ca5a0aaba3e9346ff4f0a62e4ad6ed', '1.14.4': 'da0391b9ceb51874912dca640e9422ca8a15f359e4d94bc25703922ac196cede', '1.14': '312317b601a403ab7e36278b3ad93efa6f7f7391013a1e99c9281d708245c251', '1.14.3': 'ee203647173b9a9d492794e3721c10da5333c7c282eac1125a9e253369c5b495'}
    for version,digest in pins.items():
        target=inputs/(version+'.tiny')
        if target.is_file() and hashlib.sha256(target.read_bytes()).hexdigest()==digest: continue
        cached=Path.home()/'.cache/tabbuso/intermediary'/(version+'-v2.jar')
        data=cached.read_bytes() if cached.is_file() else fetch(f'https://maven.fabricmc.net/net/fabricmc/intermediary/{version}/intermediary-{version}-v2.jar')
        with zipfile.ZipFile(io.BytesIO(data)) as z: raw=z.read('mappings/mappings.tiny')
        assert hashlib.sha256(raw).hexdigest()==digest, 'Intermediary mapping hash mismatch: '+version
        target.write_bytes(raw)
    base=inputs/'1.14.4.tiny'

    failures=[]
    for v in ('1.14','1.14.1','1.14.2','1.14.3'):
        try:
            result,classes,members=bridge(text,base,inputs/f'{v}.tiny')
            assert classes>3000 and members>10000
            assert result.count('\tf\tLnet/minecraft/class_2535;\tfield_3689\tconnection\n')==1
            assert result.count('\tm\t()Lnet/minecraft/class_2535;\tmethod_2872\tgetConnection\n')==1
            with zipfile.ZipFile(out/(v+'.jar'),'w',zipfile.ZIP_DEFLATED) as z:
                z.writestr('mappings/mappings.tiny',result)
            print(f'{v}: {classes} classes, {members} named members',flush=True)
        except Exception as exc:
            failures.append(v)
            print(f'{v}: mapping composition blocked: {exc!r}',flush=True)
    if failures: raise SystemExit(1)

if __name__=='__main__': main()

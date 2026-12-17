import hashlib,json,struct

EXPECTED = {'au/magg/tabbuso/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/neo/v1_20_2/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_20_3/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_20_4/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_20_5/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_20_6/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_21/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_21_1/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_21_10/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/neo/v1_21_11/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/neo/v1_21_2/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_21_3/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_21_4/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_21_5/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_21_6/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_21_7/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_21_8/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/neo/v1_21_9/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/neo/v26_1/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/neo/v26_1_1/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/neo/v26_1_2/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/neo/v26_2/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/neo/v26_3/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/neo/v26_4/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/v1_10_2/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_12_2/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_13_2/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_14/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_14_4/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_15/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_16/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_16_2/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_16_4/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_17/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_18/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_19/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_19_1/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_19_3/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_19_4/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_20/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_20_2/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_20_3/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_20_5/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_21/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_21_2/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_21_5/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_21_6/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_21_9/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/v1_7_10/TabClientCommands.class': 'A mod by 12BarBruise.', 'au/magg/tabbuso/v1_7_2/TabClientCommands.class': 'A mod by 12BarBruise.', 'au/magg/tabbuso/v1_7_3/TabClientCommands.class': 'A mod by 12BarBruise.', 'au/magg/tabbuso/v1_8/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_8_9/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v1_9_4/TabClientCommands.class': '12BarBruise', 'au/magg/tabbuso/v26_1/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/v26_2/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/v26_3/TabClientCommands.class': ' 12BarBruise', 'au/magg/tabbuso/v26_4/TabClientCommands.class': ' 12BarBruise'}

def need(ok,message):
    if not ok:raise RuntimeError(message)

def sha(b):return hashlib.sha256(b).hexdigest()

def parse(b):
    need(b[:4]==b'\xca\xfe\xba\xbe','Invalid class header')
    count=struct.unpack_from('>H',b,8)[0];i=1;p=10;pool=[]
    widths={3:4,4:4,5:8,6:8,7:2,8:2,9:4,10:4,11:4,12:4,15:3,16:2,17:4,18:4,19:2,20:2}
    while i<count:
        start=p;t=b[p];p+=1
        if t==1:
            length=struct.unpack_from('>H',b,p)[0];p+=2+length
        else:
            need(t in widths,'Unsupported class constant tag '+str(t));p+=widths[t]
        need(p<=len(b),'Truncated class constant');pool.append((i,t,b[start:p]));i+=1+(t in (5,6))
    return pool,b[p:]

def change(b,old,new):
    pool,tail=parse(b);matches=[i for i,t,e in pool if t==1 and e[3:]==old]
    need(len(matches)==1,'Expected one author text constant');index=matches[0]
    need(sum(t==8 and struct.unpack_from('>H',e,1)[0]==index for _,t,e in pool)==1,'Author constant must be a unique string literal')
    entry=b'\x01'+struct.pack('>H',len(new))+new
    out=b[:10]+b''.join(entry if i==index else e for i,t,e in pool)+tail
    after,newtail=parse(out)
    need(tail==newtail and len(pool)==len(after),'Class structure changed')
    need([i for (i,t,e),(j,u,f) in zip(pool,after) if (i,t,e)!=(j,u,f)]==[index],'Unexpected constant pool change')
    return out

def apply(data):
    found={n for n,b in data.items() if b'12BarBruise' in b and n.endswith('.class')}
    need(found==set(EXPECTED),'Unexpected author class inventory')
    changes={};heads=[]
    for n,old in EXPECTED.items():
        old=old.encode();new=old.replace(b'12BarBruise',b'Magg27');before=data[n];after=change(before,old,new)
        need(change(after,new,old)==before,'Exact reverse check failed '+n)
        if old.startswith(b' '):
            need(any(t==1 and e[3:]==b'12BarBruise' for i,t,e in parse(after)[0]),'Head profile lost '+n);heads.append(n)
        else:need(b'12BarBruise' not in after,'Old visible text remains '+n)
        changes[n]={'before':sha(before),'after':sha(after),'old_literal':old.decode(),'new_literal':new.decode()};data[n]=after
    need(len(changes)==58 and len(heads)==15,'Unexpected branding coverage')
    return {'visible_text':'A mod by Magg27.','changed_classes':changes,'retained_profile_classes':heads,'other_class_bytes_unchanged':True}

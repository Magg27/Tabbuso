import argparse,hashlib,json,os,re,subprocess,sys,tempfile,zipfile
from pathlib import Path
HERE=Path(__file__).resolve().parent
ROOT=HERE.parents[2]
BASE="f0543c62e15e763ad02bb95ccbe7f02c35a4ecb9595cc9d46cf3737debd074b6"
VERSION="1.3.0-test.57"
def need(ok,msg):
    if not ok:raise RuntimeError(msg)
def sha(b):return hashlib.sha256(b).hexdigest()
def combine(base,gate,client,out):
    need(sha(base.read_bytes())==BASE,'Stage 71 baseline mismatch')
    with zipfile.ZipFile(base) as z:
        need(z.testzip() is None and len(z.namelist())==len(set(z.namelist())),'Invalid baseline JAR')
        b={n:z.read(n) for n in z.namelist() if not n.endswith('/')}
    meta=json.loads(b['fabric.mod.json']);need(meta['version']=='1.3.0-test.56' and len(meta['depends']['minecraft'])==72 and '=1.7.9' not in meta['depends']['minecraft'],'Unexpected metadata')
    need(all(x[:8]==b'\xca\xfe\xba\xbe\x00\x00\x00\x34' for x in (gate,client)),'Expected Java 8 bytecode')
    b['au/magg/tabbuso/bootstrap/VersionGate.class']=gate
    b['au/magg/tabbuso/v1_7_9/TabbusoClient.class']=client
    b['tabbuso-backport-1.7.9-mixins.txt']=b['tabbuso-backport-1.7.8-mixins.txt']
    meta['version']=VERSION;meta['description']='Experimental universal renderer for 73 Minecraft releases from 1.7.2 to 26.4.';meta['depends']['minecraft'].insert(meta['depends']['minecraft'].index('=1.7.10'),'=1.7.9');b['fabric.mod.json']=(json.dumps(meta,indent=2)+'\n').encode()
    out.parent.mkdir(parents=True,exist_ok=True)
    with zipfile.ZipFile(out,'w',compression=8,compresslevel=9) as z:
        for name,data in b.items():
            i=zipfile.ZipInfo(name,(1980,1,1,0,0,0));i.create_system=3;i.compress_type=8;z.writestr(i,data,compresslevel=9)
    return {'version':VERSION,'jar_sha256':sha(out.read_bytes()),'jar_bytes':out.stat().st_size,'declared_versions':73,'family':'1.7.3','new_classes':1}
def main():
    p=argparse.ArgumentParser();p.add_argument('--jdk',type=Path,required=True);p.add_argument('--asm',required=True);p.add_argument('--brigadier',required=True);p.add_argument('--output',type=Path,required=True);p.add_argument('--allow-core-changes',action='store_true');a=p.parse_args();need(not a.allow_core_changes,'Core changes require a new checkpoint')
    need(re.match(r'javac 25(?:[.\s]|$)',subprocess.check_output([str(a.jdk/'bin/javac'),'-version'],text=True,stderr=subprocess.STDOUT)),'JDK 25 required')
    out=a.output.resolve();base=out.parent.parent/'og74-base/libs/Tabbuso-1.3.0-test.56.jar';base.parent.mkdir(parents=True,exist_ok=True)
    subprocess.run([sys.executable,str(HERE.parent/'legacy17/universal.py'),'--jdk',str(a.jdk),'--asm',a.asm,'--brigadier',a.brigadier,'--output',str(base)],check=True)
    need(sha(base.read_bytes())==BASE,'Rebuilt Stage 71 differs')
    sys.path.insert(0,str(ROOT/'multiversion/dedupe'));from source50.source_seed import fetch,LOG4J
    loader=fetch('net/fabricmc/fabric-loader/0.20.1/fabric-loader-0.20.1.jar','d0c5a082e07410aaff9de7ab196aa6b4236002870f9ba3ad5c1260fcce5110ad');log4j=fetch(LOG4J)
    with tempfile.TemporaryDirectory(prefix='og74-',dir=out.parent.parent) as tmp:
        classes=Path(tmp);subprocess.run([str(a.jdk/'bin/javac'),'--release','8','-proc:none','-cp',os.pathsep.join(map(str,(loader,log4j,base))),'-d',str(classes),str(HERE/'VersionGate.java'),str(HERE/'TabbusoClient.java')],check=True)
        result=combine(base,(classes/'au/magg/tabbuso/bootstrap/VersionGate.class').read_bytes(),(classes/'au/magg/tabbuso/v1_7_9/TabbusoClient.class').read_bytes(),out)
    (out.parent.parent/'og74-build-manifest.json').write_text(json.dumps(result,indent=2)+'\n');print(json.dumps(result,indent=2),flush=True)
if __name__=='__main__':main()

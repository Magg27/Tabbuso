import base64, io, traceback, hashlib, json, os, re, shutil, subprocess, sys, zipfile
from pathlib import Path
work,prism,source_root=map(Path,sys.argv[1:]); prism=prism.resolve()
rows=json.loads((prism/'tabbuso-test-matrix.json').read_text())['instances']
targets=['26.1','26.1.1','26.1.2','26.2','26.3','26.4']
rows=[r for r in rows if r['version'] in targets]
assert [r['version'] for r in rows]==targets
case_seconds=2
assert case_seconds in (2,3,4)
print('Regression seconds per case:',case_seconds,flush=True)
jdk=Path(os.environ.get('TABBUSO_JDK25','/usr/lib/jvm/java-25-openjdk'))
if not (jdk/'bin/javac').is_file():
    candidates=[p.parent.parent for p in (prism/'java').glob('**/bin/javac') if p.is_file()]
    candidates += [p.parent.parent for p in Path('/usr/lib/jvm').glob('*/bin/javac')]
    for p in candidates:
        result=subprocess.run([str(p/'bin/javac'),'-version'],capture_output=True,text=True)
        if re.search(r'javac 25(?:[.\s]|$)',result.stdout+result.stderr): jdk=p; break
for tool in ('javac','javap'):
    if not (jdk/'bin'/tool).is_file(): raise SystemExit('JDK 25 required; install jdk25-openjdk or set TABBUSO_JDK25')
compiler=subprocess.check_output([str(jdk/'bin/javac'),'-version'],text=True,stderr=subprocess.STDOUT).strip()
if not re.search(r'javac 25(?:[.\s]|$)',compiler): raise SystemExit('Expected JDK 25, got '+compiler)
print('Compiler:',compiler)
libroot=prism/'libraries'
def classpath(row,jar):
    version=row['version']; selected={}
    meta=prism/'meta'/'net.minecraft'/f'{version}.json'
    if meta.is_file():
        data=json.loads(meta.read_text())
        for lib in data.get('libraries',[]):
            if not isinstance(lib,dict): continue
            name=lib.get('name',''); parts=name.split(':')
            if len(parts)<3: continue
            group,artifact,ver=parts[:3]
            if group=='com.mojang' and artifact=='minecraft': continue
            classifier='-'+parts[3] if len(parts)>3 else ''
            ver=ver.split('@')[0]; classifier=classifier.split('@')[0]
            p=libroot/Path(group.replace('.','/'))/artifact/ver/f'{artifact}-{ver}{classifier}.jar'
            if p.is_file(): selected[(group,artifact,classifier)]=p
    pinned=set(selected)
    allowed=('com','org','io','it','net','commons-codec','commons-io','commons-logging','at','ca','javax','oshi','jopt-simple','lzma','netty')
    def rank(p): return tuple(int(v) for v in re.findall(r'\d+',p.parent.name))
    for group in allowed:
        if not (libroot/group).is_dir(): continue
        for p in (libroot/group).rglob('*.jar'):
            if p.name.endswith(('-sources.jar','-javadoc.jar')) or '-natives-' in p.name or 'minecraft-' in p.name or p.is_symlink(): continue
            rel=p.relative_to(libroot).parts
            if len(rel)<4: continue
            artifact,ver=rel[-3:-1]; g='.'.join(rel[:-3])
            if g=='net.fabricmc' and artifact=='intermediary': continue
            if p.name!=f'{artifact}-{ver}.jar': continue
            key=(g,artifact,'')
            if key not in selected: selected[key]=p
            elif key not in pinned and rank(p)>rank(selected[key]): selected[key]=p
    loader=row['loader']; key=('net.fabricmc','fabric-loader','')
    selected[key]=libroot/f'net/fabricmc/fabric-loader/{loader}/fabric-loader-{loader}.jar'
    paths=[jar,*[p for _,p in sorted(selected.items()) if p.is_file()]]
    return os.pathsep.join(map(str,paths)),paths


def relocate(text, ns):
    return re.sub(r'au\.magg\.tabbuso(?:\.mixin(?=\.|\s*;|\s*\"))?',lambda m: 'au.magg.tabbuso.'+('mixin.'+ns if m.group().endswith('.mixin') else ns),text)

def edit(p, old, new):
    s=p.read_text(); assert old in s,(p,old); p.write_text(s.replace(old,new))

for row in rows:
    v=row['version']; ns='v'+v.replace('.','_'); folder=work/v; folder.mkdir()
    jar=Path(row['client_path']).resolve(); assert prism in jar.parents and jar.is_file()
    cp,paths=classpath(row,jar)
    for kind in ('tabbuso','benchmark'):
        source=folder/kind; shutil.copytree(source_root/'native'/v/kind,source)
        java=source/'src/main/java'; resources=source/'src/main/resources'
        for f in java.rglob('*.java'):
            f.write_text(relocate(f.read_text(),ns))
        if kind=='tabbuso':
            cfg=resources/'tabbuso.mixins.json'; m=json.loads(cfg.read_text()); m['package']='au.magg.tabbuso.mixin.'+ns; cfg.write_text(json.dumps(m,indent=2)+'\n')
            mf=resources/'fabric.mod.json'; m=json.loads(mf.read_text()); m['entrypoints']['client']=['au.magg.tabbuso.'+ns+'.TabbusoClient']; mf.write_text(json.dumps(m,indent=2)+'\n')
        elif v!='26.4':
            d=java/'au/magg/tabbench'
            edit(d/'RegressionCases.java','DURATION=4_000_000_000L','DURATION=2_000_000_000L')
            edit(d/'RegressionCases.java','SETTLE=2_000_000_000L','SETTLE=1_000_000_000L')
            edit(d/'Regression.java','duration_per_case_s=4','duration_per_case_s=2')
            edit(d/'Regression.java','now-caseStart>=1_000_000_000L','now-caseStart>=500_000_000L')
            edit(d/'Regression.java','if(checks==0) ERRORS.add("no steady-state samples");','if(checks<2) ERRORS.add("insufficient steady-state samples: "+checks);\n        if(steady.count()<8) ERRORS.add("insufficient steady-state frames: "+steady.count());')
            edit(d/'FrameStats.java','    public String report() {','    public int count() { return count; }\n    public String report() {')
        dest=folder/(kind+'-classes'); dest.mkdir()
        files=sorted(p for p in java.rglob('*.java') if p.name!='TabModMenu.java')
        result=subprocess.run([str(jdk/'bin/javac'),'--release','21','-proc:none','-Xmaxerrs','200','-cp',cp,'-d',str(dest),*map(str,files)],stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True,timeout=180)
        (folder/(kind+'-compile.txt')).write_text(result.stdout)
        if result.returncode: raise SystemExit(f'{v} {kind}: compilation failed; see report')
        with zipfile.ZipFile(folder/(kind+'.jar'),'w',zipfile.ZIP_DEFLATED) as z:
            for b in (dest,resources):
                for f in sorted(b.rglob('*')):
                    if f.is_file(): z.write(f,f.relative_to(b).as_posix())
        shutil.rmtree(dest)
        print(v,kind,'COMPILE PASS',flush=True)

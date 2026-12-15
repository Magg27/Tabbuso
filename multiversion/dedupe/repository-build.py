import argparse, hashlib, importlib.util, json, os, re, shutil, subprocess, sys, tempfile, zipfile
from pathlib import Path

ROOT=Path(__file__).resolve().parents[2]
DEDUP=ROOT/'multiversion/dedupe'
SEED=DEDUP/'build-inputs/Tabbuso-1.3.0-test.31.jar'
BASE_SHA='5b570adc3936398fd2d76a629ea02f83aeb0ae75ab2f66635d26364c28dbebc3'
GROUPS=[('40','Relocate',['TabLayout','TabBackdrop','TabOpenState','TabDecorationClock','TabProfile'],294,6),('41','Relocate41',['TabSettings','AdaptiveLayout','TabDirtyPlan','TabCacheBounds','TabConfigFile'],797,16),('42','Relocate42',['TabCommandConfig','TabRenderBenchmark','TabVisualState','TabPreparedText','Java8Collections'],455,10)]

def need(ok,msg):
    if not ok: raise RuntimeError(msg)

def sha(p): return hashlib.sha256(p.read_bytes()).hexdigest()

def run(*args,**kwargs): subprocess.run([str(a) for a in args],check=True,**kwargs)

def entries(p):
    with zipfile.ZipFile(p) as z:
        need(z.testzip() is None and len(set(z.namelist()))==len(z.namelist()),'Invalid ZIP '+str(p))
        return {n:hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist()}

def repack(raw,out,timestamp=(1980,1,1,0,0,0)):
    with zipfile.ZipFile(raw) as z,zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=9) as dst:
        for n in z.namelist():
            i=zipfile.ZipInfo(n,timestamp); i.create_system=3; i.compress_type=zipfile.ZIP_DEFLATED
            dst.writestr(i,z.read(n),compresslevel=9)

def verify_sources():
    expected=json.loads((DEDUP/'build-inputs/legacy-source-hashes.json').read_text())
    actual={str(p.relative_to(ROOT)):sha(p) for p in legacy_paths()}
    missing=sorted(expected.keys()-actual.keys());extra=sorted(actual.keys()-expected.keys());changed=sorted(n for n in expected.keys()&actual.keys() if expected[n]!=actual[n])
    need(not (missing or extra or changed),f'Pinned renderer source snapshots differ: missing={missing[:10]} extra={extra[:10]} changed={changed[:10]}. Rebuild the renderer seed from source before changing these files.')

def legacy_paths():
    paths=set(p for p in (ROOT/'src/main').rglob('*') if p.is_file())
    for base in (ROOT/'multiversion/backports',ROOT/'multiversion/native'):
        for d in base.rglob('main'):
            if d.parent.name=='src' and d.parent.parent.name=='tabbuso': paths.update(p for p in d.rglob('*') if p.is_file())
    paths.update(p for p in (ROOT/'multiversion/src').rglob('*') if p.is_file())
    paths.update(p for p in (ROOT/'multiversion/backports').rglob('bootstrap/*.java') if p.is_file())
    paths.add(ROOT/'LICENSE')
    return sorted(paths)

def main():
    ap=argparse.ArgumentParser();ap.add_argument('--jdk',type=Path,required=True);ap.add_argument('--asm',required=True);ap.add_argument('--brigadier',required=True);ap.add_argument('--output',type=Path,required=True);ap.add_argument('--allow-core-changes',action='store_true');a=ap.parse_args()
    javac=a.jdk/'bin/javac';java=a.jdk/'bin/java';compiler=subprocess.check_output([str(javac),'-version'],stderr=subprocess.STDOUT,text=True).strip();need(re.match(r'javac 25(?:[.\s]|$)',compiler),compiler+'; JDK 25 required')
    need(sha(SEED)==BASE_SHA,'Pinned Stage38 input checksum mismatch');verify_sources()
    expected=json.loads((DEDUP/'build-inputs/checkpoint-entries.json').read_text())
    a.output=a.output.resolve();a.output.parent.mkdir(parents=True,exist_ok=True)
    with tempfile.TemporaryDirectory(prefix='universal-',dir=a.output.parent.parent) as td:
        work=Path(td);tools=work/'tools';tools.mkdir();core=DEDUP/'core';baseline=SEED
        def tool(name,*args,stdout=None):
            run(java,'-cp',str(tools)+os.pathsep+a.asm,name,*args,stdout=stdout)
        def check(stage,p):
            actual=entries(p);ref=expected[stage];need(set(actual)==set(ref),'Stage '+stage+' entry inventory mismatch')
            diff=[n for n in actual if actual[n]!=ref[n]]
            if not a.allow_core_changes:need(not diff,'Stage '+stage+' differs from tested checkpoint: '+str(diff[:20])+' ('+str(len(diff))+' entries)')
            print('Stage '+stage+': '+str(p.stat().st_size)+' bytes; '+str(len(actual))+' entries; '+str(len(diff))+' content differences',flush=True)
        tool_sources=[DEDUP/'Relocate.java',DEDUP/'stage41/Relocate41.java',DEDUP/'stage42/Relocate42.java',DEDUP/'stage43/Family43.java',DEDUP/'stage44/Partial44.java',DEDUP/'stage45/Extract45.java']
        run(javac,'--release','25','-cp',a.asm,'-d',tools,*tool_sources)
        for stage,name,names,removed,added in GROUPS:
            folder=work/('stage'+stage);folder.mkdir();compiled=folder/'core';compiled.mkdir();raw=folder/'raw.jar';out=folder/'out.jar'
            run(javac,'--release','8','-d',compiled,*[core/(n+'.java') for n in sorted(names)])
            with (folder/'relocation.log').open('w') as log:tool(name,*(['production'] if stage!='40' else []),baseline,raw,compiled,stdout=log)
            repack(raw,out);old=entries(baseline);new=entries(out)
            need(len(old.keys()-new.keys())==removed and len(new.keys()-old.keys())==added,'Unexpected core relocation inventory')
            with zipfile.ZipFile(out) as z:
                for n in new.keys()-old.keys():need(n.startswith('au/magg/tabbuso/core/') and z.read(n)[6:8]==b'\x004','Invalid shared class '+n)
            check(stage,out);baseline=out
        def load(stage,name):
            path=DEDUP/('stage'+stage);sys.path.insert(0,str(path))
            for mod in ('validate','build43'):sys.modules.pop(mod,None)
            spec=importlib.util.spec_from_file_location('repository_stage'+stage,path/(name+'.py'));m=importlib.util.module_from_spec(spec);spec.loader.exec_module(m);sys.path.pop(0);return m
        def command(name):return [str(java),'-cp',str(tools)+os.pathsep+a.asm,name]
        for stage,name,method,clazz in [('43','build43','build_archive','Family43'),('44','build44','build','Partial44')]:
            folder=work/('stage'+stage);folder.mkdir();out=folder/'out.jar';m=load(stage,name);m.BASE_SHA=sha(baseline);getattr(m,method)(baseline,out,folder,command(clazz));check(stage,out);baseline=out
        folder=work/'stage45';folder.mkdir();compiled=folder/'core';compiled.mkdir();raw=folder/'raw.jar';out=folder/'out.jar'
        run(javac,'--release','8','-cp',os.pathsep.join((str(baseline),a.brigadier)),'-d',compiled,core/'TabConfigController.java',core/'TabCommandRegistration.java')
        tool('Extract45',baseline,raw);m=load('45','build45');m.BASE_SHA=sha(baseline);links,_=m.assemble(baseline,raw,compiled,out,folder);check('45',out)
        tests=folder/'tests';tests.mkdir();classpath=os.pathsep.join((str(out),a.brigadier));run(javac,'--release','8','-cp',classpath,'-d',tests,DEDUP/'stage45/ControllerTest45.java',DEDUP/'stage45/CommandTest45.java')
        for name in ('ControllerTest45','CommandTest45'):run(java,'-Xverify:all','-cp',os.pathsep.join((str(tests),classpath)),name)
        final=folder/'final.jar';repack(out,final,(2026,12,15,14,9,6));need(entries(final)==entries(out),'Final repack changed content')
        with zipfile.ZipFile(final) as z:
            meta=json.loads(z.read('fabric.mod.json'));need(meta['version']=='1.3.0-test.37' and len(meta['depends']['minecraft'])==49,'Incorrect universal metadata');need(not any(n.startswith('au/magg/tabbench/') or n.endswith(('.so','.dll','.dylib')) for n in z.namelist()),'Unexpected benchmark/native payload');need(sum(n.endswith('.class') for n in z.namelist())==683,'Unexpected class count')
        need(final.stat().st_size<1600000,'Unexpected JAR size');os.replace(final,a.output)
        report={'version':meta['version'],'compiler':compiler,'seed_sha256':BASE_SHA,'jar_sha256':sha(a.output),'jar_bytes':a.output.stat().st_size,'shared_member_checks':links,'checkpoint_content_verified':not a.allow_core_changes,'all_49_versions_declared':True,'minecraft_runtime_tests_performed':False,'renderer_seed_recompiled':False,'original_stage45_sha256':'0c9f2814dcc2b11199b3c8a35571982ec1adb514f5036cf4c72a4ef5c518586a','original_stage45_archive_identical':sha(a.output)=='0c9f2814dcc2b11199b3c8a35571982ec1adb514f5036cf4c72a4ef5c518586a'}
        (a.output.parent.parent/'universal-build-manifest.json').write_text(json.dumps(report,indent=2)+'\n');print(json.dumps(report,indent=2),flush=True)

if __name__=='__main__':main()

import argparse,os,subprocess,sys
from pathlib import Path
from build import run_build
p=argparse.ArgumentParser();p.add_argument('--jdk',type=Path,required=True);p.add_argument('--asm',required=True);p.add_argument('--brigadier',required=True);p.add_argument('--output',type=Path,required=True);p.add_argument('--allow-core-changes',action='store_true');a=p.parse_args()
root=Path(__file__).resolve().parents[3];out=a.output.resolve();base=out.parent.parent/'og-base/libs/Tabbuso-1.3.0-test.41.jar';base.parent.mkdir(parents=True,exist_ok=True)
if a.allow_core_changes:raise RuntimeError('OG integration requires verified Fabric baseline; update its checkpoint before changing the shared core')
subprocess.run([sys.executable,str(root/'multiversion/dedupe/repository-build.py'),'--jdk',str(a.jdk),'--asm',a.asm,'--brigadier',a.brigadier,'--output',str(base)],check=True)
run_build(root,a.jdk,base,out)

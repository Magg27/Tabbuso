import json, re, subprocess, sys, zipfile, os
from pathlib import Path

root=Path(sys.argv[1]); prism=Path(sys.argv[2]); output=Path(sys.argv[3])
rows=json.loads((prism/'tabbuso-test-matrix.json').read_text())['instances']
classes=set()
for f in (root/'src/main/java').rglob('*.java'):
    classes.update(re.findall(r'^import ((?:net\.minecraft|com\.mojang\.blaze3d)\.[\w.]+);',f.read_text(),re.M))
classes=sorted(classes)
javap=Path('/usr/lib/jvm/java-25-openjdk/bin/javap')
if not javap.is_file(): javap='javap'
with output.open('w') as report:
    report.write('Tabbuso forward-port API inventory. Existing 1.21.11 Mojang-named imports; presence is not API compatibility.\n')
    for row in rows:
        if not row['version'].startswith('26.'): continue
        jar=Path(row['client_path']).resolve()
        assert prism.resolve() in jar.parents
        with zipfile.ZipFile(jar) as z: names=set(z.namelist())
        found=[]; missing=[]
        for cls in classes:
            parts=cls.split('.')
            candidates=['/'.join(parts)+'.class']+['/'.join(parts[:i])+'$'+'$'.join(parts[i:])+'.class' for i in range(len(parts)-1,1,-1)]
            matched=next((n for n in candidates if n in names),None)
            if matched: found.append(matched[:-6].replace('/','.'))
            else: missing.append(cls)
        report.write(f'\n=== Minecraft {row["version"]} | {jar.name} ===\n')
        report.write(f'Found {len(found)}/{len(classes)} imports; missing or relocated:\n'+'\n'.join(missing)+'\n')
        if found:
            result=subprocess.run([str(javap),'-classpath',str(jar),'-p','-s',*sorted(set(found))],stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True)
            report.write(f'javap exit={result.returncode}\n'+result.stdout+'\n')
print('Forward-port API inventory:',output)

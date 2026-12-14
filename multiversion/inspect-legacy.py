import json, re, subprocess, sys, zipfile
from pathlib import Path

prism=Path(sys.argv[1]).resolve()
project=Path(sys.argv[2]).resolve()
rows=json.loads((prism/'tabbuso-test-matrix.json').read_text())['instances']
legacy=[r for r in rows if tuple(map(int,r['version'].split('.')[:2])) in ((1,14),(1,15))]
assert len(legacy)==8
src=project/'multiversion/src/au/magg/tabbuso'


def choose_method(text):
    methods=[]; declaration=''
    for line in text.splitlines():
        line=line.strip()
        if line.endswith(';') and not line.startswith('descriptor:'): declaration=line
        elif line=='descriptor: (IIF)V':
            match=re.fullmatch(r'public (?!.*\bstatic\b)(?:\w+ )*void ([\w$]+)\(int, int, float\);',declaration)
            if match: methods.append(match[1])
    if 'method_25394' in methods: return 'method_25394'
    if len(methods)==1: return methods[0]
    raise RuntimeError(f'Cannot uniquely identify legacy title render method: {methods}\n{text}')


def inspect_row(row):
    folder=Path(row['directory']).resolve(strict=True)
    marker=json.loads((folder/'.tabbuso-test.json').read_text())
    assert folder.parent==(prism/'instances').resolve() and marker['id']==row['id']==folder.name and marker['version']==row['version']
    games={x.resolve() for x in (folder/'minecraft',folder/'.minecraft') if x.is_dir()}
    assert len(games)==1
    game=games.pop(); assert game.parent==folder
    jars=set()
    for cache in (game/'.fabric',folder/'.fabric'):
        jars.update(cache.rglob('client-intermediary.jar'))
    methods=set()
    for jar in sorted(jars):
        try:
            with zipfile.ZipFile(jar) as z:
                if 'net/minecraft/class_442.class' not in z.namelist(): continue
        except zipfile.BadZipFile: continue
        output=subprocess.check_output(['javap','-classpath',str(jar),'-p','-s','net.minecraft.class_442'],text=True)
        method=choose_method(output)
        methods.add(method)
        print(f'{row["version"]}: title render {method}(IIF)V from {jar}')
    if len(methods)!=1: raise RuntimeError(f'{row["version"]}: expected one verified render hook in local remapped caches, found {methods}; send this report')
    return methods.pop()


def main():
    groups={}
    for row in legacy: groups.setdefault(inspect_row(row),[]).append(row['version'])
    selector=src/'bootstrap/MixinSelector.java'
    old='        selected.add(VersionGate.nativeNames() ? "NativeTitleProbeMixin" : "IntermediaryTitleProbeMixin");'
    text=selector.read_text(); assert text.count(old)==1
    lines=[]
    for i,(method,versions) in enumerate(sorted(groups.items())):
        name=f'LegacyTitleProbeMixin{i}'
        body='''package au.magg.tabbuso.mixin;
import org.apache.logging.log4j.LogManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets = "net.minecraft.class_442", remap = false)
public abstract class CLASSNAME {
    @Unique private boolean tabbuso$menuReported;
    @Inject(method = "METHODNAME(IIF)V", at = @At("RETURN"), require = 1, remap = false)
    private void tabbuso$smokeMenu(CallbackInfo ci) {
        if (!tabbuso$menuReported) {
            tabbuso$menuReported = true;
            LogManager.getLogger("Tabbuso").info("[Tabbuso smoke] TITLE_INIT legacy-render");
        }
    }
}
'''.replace('CLASSNAME',name).replace('METHODNAME',method)
        (src/'mixin'/f'{name}.java').write_text(body)
        conditions=' || '.join(f'"{v}".equals(VersionGate.version())' for v in versions)
        lines.append(f'        {"else " if i else ""}if ({conditions}) selected.add("{name}");')
    lines.append('        else selected.add(VersionGate.nativeNames() ? "NativeTitleProbeMixin" : "IntermediaryTitleProbeMixin");')
    selector.write_text(text.replace(old,'\n'.join(lines)))
    print(f'Legacy title render probe groups: {groups}')


if __name__=='__main__': main()

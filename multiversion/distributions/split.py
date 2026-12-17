import collections
import hashlib
import json
import pathlib
import re
import struct
import sys
import tempfile
import zipfile

source = pathlib.Path(sys.argv[1]).expanduser().resolve()
output = pathlib.Path(sys.argv[2]).expanduser().resolve()
expected = '5cfdaf3b75d87c43fbe98547fb0f58b8696dc61adbbcfc877ab12431b6abe8de'
prefix = 'au/magg/tabbuso/'

def require(condition, message):
    if not condition:
        raise SystemExit(message)

def digest(data):
    return hashlib.sha256(data).hexdigest()

def version_key(version):
    return tuple(map(int, version.split('.')))

def utf8_constants(data):
    require(data[:4] == b'\xca\xfe\xba\xbe', 'Invalid class file')
    count = struct.unpack_from('>H', data, 8)[0]
    offset = 10
    index = 1
    while index < count:
        tag = data[offset]
        offset += 1
        if tag == 1:
            length = struct.unpack_from('>H', data, offset)[0]
            offset += 2
            yield data[offset:offset+length].decode('utf-8', errors='replace')
            offset += length
        elif tag in (5, 6):
            offset += 8
            index += 1
        elif tag in (3, 4, 9, 10, 11, 12, 17, 18):
            offset += 4
        elif tag in (7, 8, 16, 19, 20):
            offset += 2
        elif tag == 15:
            offset += 3
        else:
            raise SystemExit(f'Unsupported class constant tag {tag}')
        index += 1

require(source.is_file(), f'Universal JAR not found: {source}')
original = source.read_bytes()
require(digest(original) == expected, 'Input SHA-256 does not match the verified Stage 107 release. No files changed.')
with zipfile.ZipFile(source) as z:
    require(z.testzip() is None, 'Corrupt input JAR')
    require(len(z.namelist()) == len(set(z.namelist())), 'Duplicate input entries')
    entries = {n: z.read(n) for n in z.namelist() if not n.endswith('/')}
classes = {n for n in entries if n.endswith('.class')}
require(all(n.startswith(prefix) for n in classes), 'Unexpected class namespace')
metadata = json.loads(entries['fabric.mod.json'])
require(metadata['id'] == 'tabbuso' and metadata['version'] == '1.3.0', 'Unexpected mod identity')
all_fabric = sorted([v.removeprefix('=') for v in metadata['depends']['minecraft']], key=version_key)
legacy = [v for v in all_fabric if version_key(v) < (1, 14)]
fabric = [v for v in all_fabric if version_key(v) >= (1, 14)]
quilt = [v for v in fabric if (1, 14, 4) <= version_key(v) <= (26, 3)]
neo = sorted(entries['tabbuso-neo-versions.txt'].decode().split(), key=version_key)
require([len(v) for v in (legacy, fabric, quilt, neo)] == [24, 49, 44, 23], 'Unexpected version matrix')
require('1.20.1' not in neo, 'Unexpected NeoForge 1.20.1')
name_pattern = re.compile(r'au(?:/|\.)magg(?:/|\.)tabbuso(?:/|\.)(?:[A-Za-z0-9_$]+(?:/|\.))*[A-Za-z0-9_$]+')
references = {}
for name in sorted(classes):
    found = set()
    for constant in utf8_constants(entries[name]):
        for match in name_pattern.finditer(constant):
            candidate = match.group().replace('.', '/') + '.class'
            if candidate in classes:
                found.add(candidate)
    references[name] = found

def package_classes(package):
    return {n for n in classes if n.startswith(package)}

def registry_for(v):
    if v == '1.21.11':
        return 'tabbuso-baseline-mixins.txt'
    family = 'native' if v.startswith('26.') else 'backport'
    return f'tabbuso-{family}-{v}-mixins.txt'

def namespace(v):
    return 'v' + v.replace('.', '_')

def json_bytes(value):
    return (json.dumps(value, indent=2, ensure_ascii=False) + '\n').encode()

def make_distribution(loader, versions):
    is_neo = loader == 'neoforge'
    chosen = {n: entries[n] for n in ('LICENSE', 'pack.mcmeta', 'META-INF/MANIFEST.MF')}
    chosen.update({n: b for n, b in entries.items() if n.startswith('assets/')})
    roots = set()
    registrations = []
    if is_neo:
        for n in ('META-INF/mods.toml', 'META-INF/neoforge.mods.toml', 'tabbuso.neoforge.mixins.json', 'tabbuso-neo-versions.txt'):
            chosen[n] = entries[n]
        roots.update(package_classes(prefix+'neo/'))
        registrations = [(v, f'tabbuso-neo-{v}-mixins.txt') for v in versions]
        mixin_prefix = prefix+'neo/mixin/'
    else:
        fm = json.loads(entries['fabric.mod.json'])
        fm['depends']['minecraft'] = ['='+v for v in versions]
        chosen['fabric.mod.json'] = json_bytes(fm)
        chosen['tabbuso.mixins.json'] = entries['tabbuso.mixins.json']
        manifest = entries['META-INF/MANIFEST.MF']
        chosen['META-INF/MANIFEST.MF'] = re.sub(rb'(?m)^MixinConfigs: tabbuso\.neoforge\.mixins\.json\r?\n', b'', manifest)
        roots.update(package_classes(prefix+'bootstrap/'))
        roots.update(package_classes(prefix+'core/'))
        for probe in ('IntermediaryTitleProbeMixin', 'LegacyTitleProbeMixin0', 'NativeTitleProbeMixin'):
            roots.add(prefix+'mixin/'+probe+'.class')
        for v in versions:
            if v == '1.21.11':
                roots.update(n for n in classes if n.startswith(prefix) and '/' not in n[len(prefix):])
            else:
                roots.update(package_classes(prefix+namespace(v)+'/'))
            client = prefix+('' if v == '1.21.11' else namespace(v)+'/')+'TabbusoClient.class'
            require(client in roots, f'Missing entrypoint {v}')
        registrations = [(v, registry_for(v)) for v in versions]
        mixin_prefix = prefix+'mixin/'
    for version, registry in registrations:
        require(registry in entries, f'Missing registry {registry}')
        chosen[registry] = entries[registry]
        for name in entries[registry].decode().splitlines():
            if not name.strip():
                continue
            target = mixin_prefix+name.strip().replace('.', '/')+'.class'
            require(target in classes, f'Missing Mixin {target}')
            roots.add(target)
    if not is_neo:
        for n in tuple(roots):
            if n.startswith(mixin_prefix) and '/' in n[len(mixin_prefix):]:
                family = n[len(mixin_prefix):].split('/')[0]
                roots.update(package_classes(prefix+family+'/'))
                roots.update(package_classes(mixin_prefix+family+'/'))
    def deps(name):
        found = references[name].copy()
        if name == prefix+'bootstrap/ClientBootstrap.class' and '1.21.11' not in versions:
            found.discard(prefix+'TabbusoClient.class')
        return found
    retained = set(roots)
    queue = collections.deque(sorted(roots))
    while queue:
        n = queue.popleft()
        require(n in classes, f'Missing root class {n}')
        for dep in sorted(deps(n)-retained):
            retained.add(dep)
            queue.append(dep)
    require(all(deps(n) <= retained for n in retained), 'Class dependency closure failed')
    require(all(n.startswith(prefix+'neo/') == is_neo for n in retained), 'Cross-loader dependency detected')
    if loader == 'legacyfabric':
        require(all(struct.unpack_from('>H', entries[n], 6)[0] <= 52 for n in retained), 'Legacy distribution contains non-Java-8 class')
    chosen.update({n: entries[n] for n in retained})
    return chosen, retained, registrations

output.mkdir(parents=True, exist_ok=True)
report = {'source': str(source), 'source_sha256': expected, 'source_bytes': len(original), 'distributions': [], 'runtime_tested': False}
with tempfile.TemporaryDirectory(prefix='.tabbuso-split-', dir=output) as tmp:
    temp = pathlib.Path(tmp)
    for loader, versions in [('fabric', fabric), ('legacyfabric', legacy), ('quilt', quilt), ('neoforge', neo)]:
        chosen, retained, registrations = make_distribution(loader, versions)
        filename = f'Tabbuso-1.3.0-{loader}.jar'
        path = temp/filename
        with zipfile.ZipFile(path, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=9) as z:
            for n, b in sorted(chosen.items()):
                info = zipfile.ZipInfo(n, (1980, 1, 1, 0, 0, 0))
                info.compress_type = zipfile.ZIP_DEFLATED
                info.external_attr = 0o100644 << 16
                z.writestr(info, b, compress_type=zipfile.ZIP_DEFLATED, compresslevel=9)
        with zipfile.ZipFile(path) as z:
            require(z.testzip() is None, f'Corrupt output {filename}')
            require(set(z.namelist()) == set(chosen), f'Entry mismatch {filename}')
            require(all(z.read(n) == entries[n] for n in retained), f'Changed bytecode {filename}')
            require(all(z.read(n) == entries[n] for _, n in registrations), f'Changed registry {filename}')
            require(z.read('LICENSE') == entries['LICENSE'], f'Changed license {filename}')
            if loader == 'neoforge':
                require('fabric.mod.json' not in z.namelist(), 'Unexpected Fabric metadata')
            else:
                require('META-INF/mods.toml' not in z.namelist() and 'META-INF/neoforge.mods.toml' not in z.namelist(), 'Unexpected NeoForge metadata')
                require(json.loads(z.read('fabric.mod.json'))['depends']['minecraft'] == ['='+v for v in versions], 'Minecraft metadata mismatch')
        size = path.stat().st_size
        require(size < len(original), f'Output not smaller: {filename}')
        report['distributions'].append({'file': filename, 'loader': loader, 'minecraft_versions': versions, 'bytes': size, 'sha256': digest(path.read_bytes()), 'classes': len(retained), 'unchanged_class_bytes': True, 'mixin_registries': len(registrations)})
        print(f'{filename}: {size:,} bytes, {len(versions)} versions, {len(retained)} classes')
    require(len({x['sha256'] for x in report['distributions']}) == 4, 'Duplicate distribution hashes')
    require(digest(source.read_bytes()) == expected, 'Input changed during splitting')
    (temp/'distribution-manifest.json').write_bytes(json_bytes(report))
    for path in sorted(temp.iterdir()):
        target = output/path.name
        require(not target.exists() or (target.is_file() and target.read_bytes() == path.read_bytes()), f'Existing different output: {target}. Choose another output directory.')
    for path in sorted(temp.iterdir()):
        target = output/path.name
        if not target.exists():
            path.replace(target)
print(f'All four distributions verified: {output}')
print('Original universal JAR unchanged. Distribution files generated from the verified 1.3.0 release input.')

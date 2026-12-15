import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

public final class Relocate {
    static final String BASE = "au/magg/tabbuso/";
    static final Set<String> TYPES = Set.of("TabLayout", "TabBackdrop", "TabOpenState", "TabDecorationClock", "TabProfile");
    static String target(String name) {
        if (!name.startsWith(BASE)) return name;
        String local = name.substring(BASE.length());
        if (local.matches("v[0-9]+(?:_[0-9]+)+/.*")) local = local.substring(local.indexOf('/') + 1);
        if (local.indexOf('/') >= 0) return name;
        String top = local.split("\\$", 2)[0];
        return TYPES.contains(top) ? BASE + "core/" + local : name;
    }
    static final class Mapping extends Remapper {
        boolean changed;
        @Override public String map(String name) {
            String mapped = target(name);
            changed |= !mapped.equals(name);
            return mapped;
        }
        @Override public Object mapValue(Object value) {
            if (value instanceof String) {
                String s = (String)value;
                if (!target(s.replace('.', '/')).equals(s.replace('.', '/'))) throw new IllegalStateException("Reflective class string: " + s);
            }
            return super.mapValue(value);
        }
    }
    public static void main(String[] args) throws Exception {
        Path input = Path.of(args[0]), output = Path.of(args[1]), core = Path.of(args[2]);
        int removed = 0, changed = 0, copied = 0;
        Set<String> added = new TreeSet<>();
        try (ZipFile z = new ZipFile(input.toFile()); ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(output))) {
            out.setLevel(9);
            for (ZipEntry e : Collections.list(z.entries())) {
                String name = e.getName();
                byte[] bytes = z.getInputStream(e).readAllBytes();
                if (name.endsWith(".class")) {
                    ClassReader r = new ClassReader(bytes);
                    if (!name.equals(r.getClassName() + ".class")) throw new IllegalStateException(name);
                    if (!target(r.getClassName()).equals(r.getClassName())) { removed++; continue; }
                    Mapping m = new Mapping();
                    ClassWriter w = new ClassWriter(0);
                    r.accept(new ClassRemapper(w,m),0);
                    if (m.changed) { bytes = w.toByteArray(); changed++; System.out.println("REMAP " + name); }
                    else copied++;
                }
                if (name.equals("fabric.mod.json")) {
                    String old = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
                    String replacement = old.replace("\"1.3.0-test.31\"", "\"1.3.0-test.32\"");
                    if (replacement.equals(old)) throw new IllegalStateException("Version not found");
                    bytes = replacement.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                }
                write(out,added,name,bytes);
            }
            try (var paths = Files.walk(core)) {
                for (Path p : paths.filter(Files::isRegularFile).sorted().toList()) {
                    String name = core.relativize(p).toString().replace(File.separatorChar,'/');
                    byte[] bytes = Files.readAllBytes(p);
                    ClassReader r = new ClassReader(bytes);
                    if (!name.startsWith(BASE + "core/") || !name.equals(r.getClassName() + ".class") || r.readUnsignedShort(6) != 52) throw new IllegalStateException(name);
                    write(out,added,name,bytes);
                }
            }
        }
        if (removed != 294) throw new IllegalStateException("Expected 294 removed class entries, got " + removed);
        System.out.println("REMOVED="+removed+" REMAPPED="+changed+" UNCHANGED="+copied);
    }
    static void write(ZipOutputStream out, Set<String> added, String name, byte[] bytes) throws IOException {
        if (!added.add(name)) throw new IllegalStateException("Duplicate " + name);
        ZipEntry e = new ZipEntry(name); e.setTime(0); out.putNextEntry(e); out.write(bytes); out.closeEntry();
    }
}

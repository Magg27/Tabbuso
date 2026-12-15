import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

public final class Relocate42 {
    static final String BASE = "au/magg/tabbuso/";
    static final String TYPES = "TabCommandConfig|TabRenderBenchmark|TabVisualState|TabPreparedText|Java8Collections";
    static final Pattern OWN = Pattern.compile("au/magg/tabbuso/(?:v[0-9]+(?:_[0-9]+)+/)?("+TYPES+")((?:\\$[^/]+)?)");
    static final Pattern SLASH = Pattern.compile("au/magg/tabbuso/(?:v[0-9]+(?:_[0-9]+)+/)?("+TYPES+")(?=\\$|;|[^A-Za-z0-9_/$]|$)");
    static final Pattern DOT = Pattern.compile("au\\.magg\\.tabbuso\\.(?:v[0-9]+(?:_[0-9]+)+\\.)?("+TYPES+")(?=\\$|;|[^A-Za-z0-9_.$]|$)");
    static String target(String name) {
        Matcher m=OWN.matcher(name);
        return m.matches()?BASE+"core/"+m.group(1)+m.group(2):name;
    }
    static String strings(String s) {
        return DOT.matcher(SLASH.matcher(s).replaceAll(BASE+"core/$1")).replaceAll("au.magg.tabbuso.core.$1");
    }
    static final class Mapping extends Remapper {
        boolean changed;
        @Override public String map(String name) {
            String mapped=target(name);
            changed|=!mapped.equals(name);
            return mapped;
        }
        @Override public Object mapValue(Object value) {
            if(value instanceof String s) {
                String mapped=strings(s);
                changed|=!mapped.equals(s);
                return mapped;
            }
            return super.mapValue(value);
        }
    }
    static void write(ZipOutputStream out,Set<String> entries,String name,byte[] bytes) throws IOException {
        if(!entries.add(name)) throw new IllegalStateException("Duplicate "+name);
        ZipEntry e=new ZipEntry(name);e.setTime(0);out.putNextEntry(e);out.write(bytes);out.closeEntry();
    }
    public static void main(String[] args) throws Exception {
        boolean bench=args[0].equals("benchmark");
        Path input=Path.of(args[1]), output=Path.of(args[2]), core=Path.of(args[3]);
        int removed=0,changed=0,added=0;
        Set<String> entries=new HashSet<>();
        try(ZipFile z=new ZipFile(input.toFile());ZipOutputStream out=new ZipOutputStream(Files.newOutputStream(output))) {
            out.setLevel(9);
            for(ZipEntry e:Collections.list(z.entries())) {
                String name=e.getName();
                byte[] bytes=z.getInputStream(e).readAllBytes();
                if(name.endsWith(".class")) {
                    ClassReader r=new ClassReader(bytes);
                    if(!name.equals(r.getClassName()+".class")) throw new IllegalStateException(name);
                    if(!target(r.getClassName()).equals(r.getClassName())) {
                        if(bench) throw new IllegalStateException("Benchmark contains production class "+name);
                        removed++;continue;
                    }
                    Mapping m=new Mapping();
                    ClassWriter w=new ClassWriter(0);
                    r.accept(new ClassRemapper(w,m),0);
                    if(m.changed) {bytes=w.toByteArray();changed++;System.out.println("REMAP "+name);}
                } else if(name.equals("fabric.mod.json")&&!bench) {
                    String old=new String(bytes,java.nio.charset.StandardCharsets.UTF_8);
                    String next=old.replace("\"1.3.0-test.33\"","\"1.3.0-test.34\"");
                    if(old.equals(next)) throw new IllegalStateException("Version not found");
                    bytes=next.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                } else if(bench&&(name.endsWith(".json")||name.endsWith(".txt"))) {
                    String old=new String(bytes,java.nio.charset.StandardCharsets.UTF_8);
                    String next=strings(old);
                    if(!next.equals(old)) {bytes=next.getBytes(java.nio.charset.StandardCharsets.UTF_8);changed++;System.out.println("RESOURCE "+name);}
                }
                write(out,entries,name,bytes);
            }
            if(!bench) try(var paths=Files.walk(core)) {
                for(Path p:paths.filter(Files::isRegularFile).sorted().toList()) {
                    byte[] bytes=Files.readAllBytes(p);
                    ClassReader r=new ClassReader(bytes);
                    String name=core.relativize(p).toString().replace(File.separatorChar,'/');
                    if(!name.equals(r.getClassName()+".class")||!name.startsWith(BASE+"core/")||r.readUnsignedShort(6)!=52) throw new IllegalStateException(name);
                    write(out,entries,name,bytes);added++;
                }
            }
        }
        if(!bench&&removed!=455) throw new IllegalStateException("Expected 455 removed, got "+removed);
        System.out.println("REMOVED="+removed+" CHANGED="+changed+" ADDED="+added);
    }
}

import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

public final class Relocate86 {
    static final String BASE = "au/magg/tabbuso/";
    static final Set<String> SAFE = Set.of("TabDecorationClock", "TabOpenState", "TabLayout", "TabProfile");
    static final Set<String> MODS = Set.of("Lnet/minecraftforge/fml/common/Mod;", "Lnet/neoforged/fml/common/Mod;");
    static String namespace(String v) { return "v"+v.replace('.', '_'); }
    static String map(String s,String v,Set<String> shared) {
        if (!s.startsWith(BASE)) return s;
        String name=s.substring(BASE.length());
        if(shared.contains(name)) return BASE+"neo/core/"+name;
        if(name.startsWith("mixin/")) return BASE+"neo/mixin/"+namespace(v)+"/"+name.substring(6);
        return BASE+"neo/"+namespace(v)+"/"+name;
    }
    static byte[] transform(byte[] b,String v,Set<String> shared,boolean fingerprint,boolean strip) {
        ClassReader r=new ClassReader(b); ClassWriter w=new ClassWriter(0); int[] removed={0};
        ClassVisitor cv=new ClassVisitor(Opcodes.ASM9,w){
            @Override public void visit(int version,int access,String name,String sig,String parent,String[] interfaces){ super.visit(fingerprint?61:version,access,name,sig,parent,interfaces); }
            @Override public AnnotationVisitor visitAnnotation(String descriptor,boolean visible){
                if(strip && MODS.contains(descriptor)) { if(!r.getClassName().equals(BASE+"NeoTabbuso")) throw new IllegalStateException("Unexpected @Mod "+r.getClassName()); removed[0]++; return null; }
                return super.visitAnnotation(descriptor,visible);
            }
        };
        Remapper m=new Remapper(){
            @Override public String map(String n){return Relocate86.map(n,v,shared);}
            @Override public Object mapValue(Object val){
                if(val instanceof String s){
                    if(s.startsWith(BASE)) return map(s);
                    if(s.startsWith(BASE.replace('/','.'))) return map(s.replace('.','/')).replace('/','.');
                }
                return super.mapValue(val);
            }
        };
        r.accept(new ClassRemapper(cv,m),fingerprint?ClassReader.SKIP_DEBUG:0);
        if(strip && r.getClassName().equals(BASE+"NeoTabbuso") && removed[0]!=1) throw new IllegalStateException("Expected exactly one @Mod");
        return w.toByteArray();
    }
    static Map<String,byte[]> classes(Path p)throws Exception{
        Map<String,byte[]> out=new TreeMap<>();
        try(ZipFile z=new ZipFile(p.toFile())){ for(ZipEntry e:Collections.list(z.entries())) if(e.getName().endsWith(".class")){
            byte[] b=z.getInputStream(e).readAllBytes(); String n=new ClassReader(b).getClassName();
            if(!e.getName().equals(n+".class")||out.put(n,b)!=null) throw new IllegalStateException("Invalid class "+e.getName());
        }}return out;
    }
    static int major(byte[] b){return ((b[6]&255)<<8)|(b[7]&255);}
    static void put(Path out,String n,byte[] b)throws Exception{
        Path p=out.resolve(n+".class"); if(Files.exists(p))throw new IllegalStateException("Duplicate "+n); Files.createDirectories(p.getParent());Files.write(p,b);
    }
    static void annotateEntry(Path original, Path entry, String descriptor) throws Exception {
        byte[] source=classes(original).get(BASE+"NeoTabbuso");
        if(source==null)throw new IllegalStateException("Missing verified delegate in "+original);
        int[] count={0};
        new ClassReader(source).accept(new ClassVisitor(Opcodes.ASM9){
            @Override public AnnotationVisitor visitAnnotation(String d,boolean visible){
                if(!MODS.contains(d))return null;
                if(!visible||!descriptor.equals(d))throw new IllegalStateException("Unexpected entry annotation "+d);
                count[0]++;
                return new AnnotationVisitor(Opcodes.ASM9){
                    @Override public void visit(String name,Object value){
                        if("value".equals(name)){
                            if(!"tabbuso".equals(value))throw new IllegalStateException("Unexpected mod id "+value);
                            count[0]++;
                        }
                    }
                };
            }
        },ClassReader.SKIP_CODE|ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        if(count[0]!=2)throw new IllegalStateException("Expected verified @Mod(tabbuso) in "+original);
        ClassReader reader=new ClassReader(Files.readAllBytes(entry));
        ClassWriter writer=new ClassWriter(0);
        reader.accept(new ClassVisitor(Opcodes.ASM9,writer){
            @Override public AnnotationVisitor visitAnnotation(String d,boolean visible){
                if(MODS.contains(d))throw new IllegalStateException("Duplicate entry annotation "+d);
                return super.visitAnnotation(d,visible);
            }
            @Override public void visitEnd(){
                AnnotationVisitor a=super.visitAnnotation(descriptor,true);
                a.visit("value","tabbuso");
                a.visitEnd();
                super.visitEnd();
            }
        },0);
        byte[] result=writer.toByteArray();
        int[] verified={0};
        new ClassReader(result).accept(new ClassVisitor(Opcodes.ASM9){
            @Override public AnnotationVisitor visitAnnotation(String d,boolean visible){
                if(!descriptor.equals(d)||!visible)throw new IllegalStateException("Invalid bootstrap annotation "+d);
                return new AnnotationVisitor(Opcodes.ASM9){
                    @Override public void visit(String name,Object value){if("value".equals(name)&&"tabbuso".equals(value))verified[0]++;}
                };
            }
        },ClassReader.SKIP_CODE|ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        if(verified[0]!=1||major(result)!=52)throw new IllegalStateException("Invalid Java 8 entrypoint "+entry);
        Files.write(entry,result);
        System.out.println("Verified build-time entrypoint "+entry.getFileName()+" "+descriptor);
    }
    public static void main(String[] args)throws Exception{
        if(args[0].equals("entrypoints")) {
            Path bootstrap=Path.of(args[1]).resolve(BASE+"neo/bootstrap");
            annotateEntry(Path.of(args[2]),bootstrap.resolve("NeoEntry.class"),"Lnet/neoforged/fml/common/Mod;");
            return;
        }

        if(args[0].equals("benchmark")) {
            Path input=Path.of(args[1]),dest=Path.of(args[2]);String v=args[3];Set<String> shared=new TreeSet<>(Files.readAllLines(Path.of(args[4])));
            try(ZipFile z=new ZipFile(input.toFile());ZipOutputStream o=new ZipOutputStream(Files.newOutputStream(dest))){o.setLevel(9);for(ZipEntry e:Collections.list(z.entries())){
                if(e.isDirectory())continue;byte[] b=z.getInputStream(e).readAllBytes();String n=e.getName();
                if(n.endsWith(".class"))b=transform(b,v,shared,false,false);
                ZipEntry en=new ZipEntry(n);en.setTime(0);o.putNextEntry(en);o.write(b);o.closeEntry();
            }}
            return;
        }
        Path out=Path.of(args[0]);Map<String,Map<String,byte[]>> all=new LinkedHashMap<>();
        for(String line:Files.readAllLines(Path.of(args[1]))){String[] a=line.split("\t",2);all.put(a[0],classes(Path.of(a[1])));}
        Set<String> shared=new TreeSet<>();
        for(String type:SAFE){
            byte[] first=null; boolean good=true;
            for(var e:all.entrySet()){
                byte[] b=e.getValue().get(BASE+type); if(b==null){good=false;break;}
                byte[] f=transform(b,e.getKey(),Set.of(type),true,false);
                if(first==null)first=f; else if(!Arrays.equals(first,f)){good=false;break;}
                String data=new String(f,java.nio.charset.StandardCharsets.ISO_8859_1).replace(BASE+"neo/core/"+type,"");
                if(data.contains(BASE)||data.contains("net/minecraft/")||data.contains("net/neoforged/")||data.contains("net/minecraftforge/")){good=false;break;}
            }
            if(good)shared.add(type);
        }
        Files.write(Path.of(args[2]),shared);
        for(String type:shared){var e=all.entrySet().stream().min(Comparator.comparingInt(x->major(x.getValue().get(BASE+type)))).orElseThrow();put(out,BASE+"neo/core/"+type,transform(e.getValue().get(BASE+type),e.getKey(),shared,false,false));}
        for(var e:all.entrySet())for(var c:e.getValue().entrySet()){
            String n=c.getKey();if(!n.startsWith(BASE))throw new IllegalStateException("Unexpected renderer class "+n);
            if(shared.contains(n.substring(BASE.length())))continue;
            put(out,map(n,e.getKey(),shared),transform(c.getValue(),e.getKey(),shared,false,true));
        }
        System.out.println("Shared classes: "+shared);
    }
}

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

public final class Family43 {
    static final String BASE="au/magg/tabbuso/";
    static String map(String s,String from,String to) {
        if(s.equals(BASE+from+"/TabbusoClient")||s.equals("au.magg.tabbuso."+from+".TabbusoClient")) return s;
        return s.replace(BASE+from+"/",BASE+to+"/").replace(BASE+"mixin/"+from+"/",BASE+"mixin/"+to+"/").replace("au.magg.tabbuso."+from+".","au.magg.tabbuso."+to+".").replace("au.magg.tabbuso.mixin."+from+".","au.magg.tabbuso.mixin."+to+".");
    }
    static byte[] remap(byte[] bytes,String from,String to,int flags) {
        ClassReader r=new ClassReader(bytes);ClassWriter w=new ClassWriter(0);
        r.accept(new ClassRemapper(w,new Remapper(){
            @Override public String map(String s){return Family43.map(s,from,to);}
            @Override public Object mapValue(Object o){return o instanceof String s?Family43.map(s,from,to):super.mapValue(o);}
        }),flags);
        return w.toByteArray();
    }
    static SortedMap<String,byte[]> group(ZipFile z,String version) throws IOException {
        SortedMap<String,byte[]> out=new TreeMap<>();
        for(ZipEntry e:Collections.list(z.entries())){
            String n=e.getName();
            if(!n.endsWith(".class")||n.equals(BASE+version+"/TabbusoClient.class"))continue;
            if(!n.startsWith(BASE+version+"/")&&!n.startsWith(BASE+"mixin/"+version+"/"))continue;
            out.put(map(n,version,"family"),remap(z.getInputStream(e).readAllBytes(),version,"family",ClassReader.SKIP_DEBUG));
        }
        return out;
    }
    public static void main(String[] args)throws Exception{
        if(args[0].equals("verify")){
            try(ZipFile z=new ZipFile(args[1])){
                int count=0;
                for(String line:Files.readAllLines(Path.of(args[2]))){
                    String[] pair=line.split("\\t");
                    var a=group(z,pair[0]);var b=group(z,pair[1]);
                    if(a.isEmpty()||!a.keySet().equals(b.keySet()))throw new IllegalStateException("Family inventory differs "+line);
                    for(String n:a.keySet()){
                        if(!Arrays.equals(a.get(n),b.get(n)))throw new IllegalStateException("Family bytecode differs "+line+" "+n);
                        count++;
                    }
                    System.out.println("EQUIVALENT "+line+" classes="+a.size());
                }
                System.out.println("EQUIVALENT_CLASSES="+count);
            }
        }else if(args[0].equals("benchmark")){
            String from=args[3],to=args[4];int changed=0;
            try(ZipFile z=new ZipFile(args[1]);ZipOutputStream out=new ZipOutputStream(Files.newOutputStream(Path.of(args[2])))){
                out.setLevel(9);
                for(ZipEntry e:Collections.list(z.entries())){
                    String n=e.getName();byte[] data=z.getInputStream(e).readAllBytes();
                    if(n.endsWith(".class")){
                        byte[] next=remap(data,from,to,0);
                        if(!Arrays.equals(data,next)){data=next;changed++;}
                    }else if(n.endsWith(".json")||n.endsWith(".txt")){
                        String old=new String(data,java.nio.charset.StandardCharsets.UTF_8),next=map(old,from,to);
                        if(!old.equals(next)){data=next.getBytes(java.nio.charset.StandardCharsets.UTF_8);changed++;}
                    }
                    ZipEntry entry=new ZipEntry(n);entry.setTime(0);out.putNextEntry(entry);out.write(data);out.closeEntry();
                }
            }
            System.out.println("BENCHMARK_CHANGED="+changed);
        }else throw new IllegalArgumentException(args[0]);
    }
}

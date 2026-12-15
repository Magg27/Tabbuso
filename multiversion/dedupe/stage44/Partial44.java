import java.nio.file.*;
import java.util.*;
import java.util.zip.*;
import java.security.*;
import org.objectweb.asm.*;
import org.objectweb.asm.commons.*;

public final class Partial44 {
    static Map<String,String> read(String path)throws Exception{
        Map<String,String> m=new TreeMap<>();
        for(String line:Files.readAllLines(Path.of(path))){String[] p=line.split("\t");m.put(p[0],p[1]);}
        return m;
    }
    static byte[] map(byte[] bytes,Map<String,String> m,int flags){
        ClassWriter w=new ClassWriter(0);
        new ClassReader(bytes).accept(new ClassRemapper(w,new Remapper(){
            public String map(String s){return m.getOrDefault(s,s);}
            public Object mapValue(Object x){if(x instanceof String s){String v=m.get(s);if(v!=null)return v;v=m.get(s.replace('.','/'));return v==null?s:v.replace('/','.');}return super.mapValue(x);}
        }),flags);
        return w.toByteArray();
    }
    public static void main(String[] a)throws Exception{
        Map<String,String> m=read(a[2]);
        try(ZipFile z=new ZipFile(a[1])){
            if(a[0].equals("survey")){
                for(var e:Collections.list(z.entries())){
                    String n=e.getName();if(!n.endsWith(".class"))continue;
                    String name=n.substring(0,n.length()-6);
                    byte[] b=map(z.getInputStream(e).readAllBytes(),m,ClassReader.SKIP_DEBUG);
                    System.out.println(name+"\t"+HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b)));
                }
            }else if(a[0].equals("rewrite")){
                try(ZipOutputStream out=new ZipOutputStream(Files.newOutputStream(Path.of(a[3])))){
                    out.setLevel(9);
                    for(var e:Collections.list(z.entries())){
                        String n=e.getName();byte[] data=z.getInputStream(e).readAllBytes();
                        if(n.endsWith(".class")){
                            String name=n.substring(0,n.length()-6);
                            if(a[4].equals("production")&&m.containsKey(name)&&!m.get(name).equals(name))continue;
                            byte[] next=map(data,m,0);
                            if(!Arrays.equals(next,map(data,Map.of(),0)))data=next;
                        }
                        ZipEntry entry=new ZipEntry(n);entry.setTime(0);out.putNextEntry(entry);out.write(data);out.closeEntry();
                    }
                }
            }else throw new IllegalArgumentException(a[0]);
        }
    }
}

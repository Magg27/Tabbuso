import java.net.*;
import java.nio.file.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.*;

public final class Parity42 {
    static int checks;
    static void eq(Object a,Object b) {
        checks++;
        if(!Objects.equals(a,b)) throw new AssertionError(String.valueOf(a)+" != "+b);
    }
    static Object call(Object o,String method,Class<?>[] types,Object... args) throws Exception {
        return o.getClass().getMethod(method,types).invoke(o,args);
    }
    static Object cmd(Class<?> c,String s) throws Exception {
        try { return c.getMethod("action",String.class).invoke(null,s).toString(); }
        catch(InvocationTargetException e) {return e.getCause().getClass().getName()+":"+e.getCause().getMessage();}
    }
    static List<Object> probe(ClassLoader l,String p) throws Exception {
        List<Object> out=new ArrayList<>();
        Class<?> command=l.loadClass(p+"TabCommandConfig");
        for(String s: List.of("tabbuso","tabbuso config","tabbuso\tconfig","tabbuso\u2003config","tabbuso  ","tabbuso\nconfig","tabbuso blah","tabbusoX","","Tabbuso"))
            out.add(cmd(command,s));
        Class<?> builder=l.loadClass(p+"TabVisualState$TextBuilder");
        Class<?> text=l.loadClass(p+"TabVisualState$Text");
        Class<?> visual=l.loadClass(p+"TabVisualState");
        Class<?> prepared=l.loadClass(p+"TabPreparedText");
        Method append=builder.getMethod("append",int.class,Object.class);
        Method finish=builder.getMethod("finish");
        Method select=prepared.getMethod("select",prepared,text,boolean.class,Supplier.class,ToIntFunction.class);
        for(int i=0;i<40;i++){
            Object a=builder.getConstructor().newInstance(),b=builder.getConstructor().newInstance();
            for(int j=0;j<i;j++){
                int code=j%3==0?0x1F600:65+j;
                Object style=j%5==0?null:"s"+(j/3);
                append.invoke(a,code,style);append.invoke(b,code,style);
            }
            Object x=finish.invoke(a),y=finish.invoke(b);
            out.add(x.toString());out.add(x.hashCode());out.add(x.equals(y));
            Object v=visual.getConstructor().newInstance();
            Method changed=visual.getMethod("changed",Object.class,boolean.class);
            out.add(changed.invoke(v,x,false));out.add(changed.invoke(v,y,false));out.add(changed.invoke(v,y,true));
            visual.getMethod("clear").invoke(v);out.add(changed.invoke(v,y,false));
            Supplier<String> make=()->"value";ToIntFunction<String> measure=String::length;
            Object first=select.invoke(null,null,x,true,make,measure);
            Object second=select.invoke(null,first,y,true,make,measure);
            Object third=select.invoke(null,first,y,false,make,measure);
            out.add(first==second);out.add(first==third);out.add(first.equals(third));out.add(first.hashCode());out.add(first.toString());
        }
        Class<?> bench=l.loadClass(p+"TabRenderBenchmark");
        List<String> log=new ArrayList<>();
        Object b=bench.getConstructor(boolean.class,Consumer.class).newInstance(true,(Consumer<String>)log::add);
        Method begin=bench.getMethod("begin",long.class,int.class),end=bench.getMethod("end",long.class);
        for(int i=0;i<570;i++){long now=i*100000000L;out.add(begin.invoke(b,now,372).toString());end.invoke(b,now+1234);}
        out.addAll(log);
        return out;
    }
    public static void main(String[] args) throws Exception {
        try(URLClassLoader a=new URLClassLoader(new URL[]{Path.of(args[0]).toUri().toURL()},null);
            URLClassLoader b=new URLClassLoader(new URL[]{Path.of(args[1]).toUri().toURL()},null)){
            List<Object> next=probe(b,"au.magg.tabbuso.core.");
            for(String p:List.of("v1_14.","v1_16_5.","v1_17_1.","","v26_4.")){
                List<Object> old=probe(a,"au.magg.tabbuso."+p);
                eq(old.size(),next.size());
                for(int i=0;i<old.size();i++)eq(old.get(i),next.get(i));
            }
        }
        System.out.println("PARITY_CHECKS="+checks);
    }
}

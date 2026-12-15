import java.lang.reflect.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;

public final class Parity {
    static int checks;
    static void same(Object a,Object b) {
        checks++;
        if (!Objects.equals(a,b)) throw new AssertionError(a+" != "+b);
    }
    static Object call(Object o,String name,Class<?>[] types,Object... args) throws Exception {
        try { return o.getClass().getMethod(name,types).invoke(o,args); }
        catch (InvocationTargetException e) { return e.getCause().getClass().getName()+":"+e.getCause().getMessage(); }
    }
    static Object create(ClassLoader l,String ns,String name) throws Exception { return Class.forName(ns+name,true,l).getConstructor().newInstance(); }
    static void compare(ClassLoader old,ClassLoader next,String ns) throws Exception {
        String core="au.magg.tabbuso.core.";
        Random r=new Random(719);
        Object a=create(old,ns,"TabLayout"), b=create(next,core,"TabLayout");
        Class<?>[] ii={int.class,int.class}, i={int.class}, none={}, lb={long.class,boolean.class}, lng={long.class}, li={long.class,int.class};
        for(int j=0;j<2048;j++) {
            int count=j%9==0?new int[]{-1,0,1,65536,65537}[j%5]:r.nextInt(65537);
            int limit=j%7==0?new int[]{Integer.MIN_VALUE,-1,0,1,Integer.MAX_VALUE}[j%5]:r.nextInt(2000);
            same(call(a,"compute",ii,count,limit),call(b,"compute",ii,count,limit));
            same(call(a,"columns",none),call(b,"columns",none)); same(call(a,"rows",none),call(b,"rows",none));
            same(call(a,"computeColumns",ii,count,limit),call(b,"computeColumns",ii,count,limit));
            same(call(a,"columns",none),call(b,"columns",none)); same(call(a,"rows",none),call(b,"rows",none));
            same(call(a,"column",i,Math.max(0,count-1)),call(b,"column",i,Math.max(0,count-1)));
            same(call(a,"row",i,Math.max(0,count-1)),call(b,"row",i,Math.max(0,count-1)));
        }
        a=create(old,ns,"TabOpenState"); b=create(next,core,"TabOpenState");
        for(int j=0;j<1024;j++) {String method=new String[]{"open","hide","reset"}[r.nextInt(3)];same(call(a,method,none),call(b,method,none));}
        a=create(old,ns,"TabDecorationClock"); b=create(next,core,"TabDecorationClock"); long now=Long.MAX_VALUE-500000000;
        for(int j=0;j<2048;j++) { now+=r.nextInt(300000000);boolean force=r.nextInt(9)==0;same(call(a,"sample",lb,now,force),call(b,"sample",lb,now,force));if(j%31==0)same(call(a,"reset",none),call(b,"reset",none));}
        Class<?> oa=Class.forName(ns+"TabBackdrop",true,old), nb=Class.forName(core+"TabBackdrop",true,next);
        Class<?> of=Class.forName(ns+"TabBackdrop$Fill",true,old), nf=Class.forName(core+"TabBackdrop$Fill",true,next);
        for(int j=0;j<512;j++) {
            Object[] x={r.nextInt(300)-10,r.nextInt(250),r.nextInt(20),r.nextInt(100),r.nextInt(1000),r.nextInt(6),r.nextInt(6),9};
            same(draw(oa,of,x),draw(nb,nf,x));
        }
        a=create(old,ns,"TabProfile");b=create(next,core,"TabProfile");now=1;
        for(int j=0;j<1024;j++) {
            now+=r.nextInt(30000000)+1;same(call(a,"begin",lng,now),call(b,"begin",lng,now));
            if(j%3!=0){same(call(a,"collectBegin",lng,now+10),call(b,"collectBegin",lng,now+10));same(call(a,"collectEnd",li,now+200,j),call(b,"collectEnd",li,now+200,j));}
            same(call(a,"end",lng,now+1000),call(b,"end",lng,now+1000));if(j%43==0)same(call(a,"close",none),call(b,"close",none));
        }
        same(call(a,"close",none),call(b,"close",none));
    }
    static List<String> draw(Class<?> type,Class<?> fill,Object[] x) throws Exception {
        List<String> result=new ArrayList<>();Object callback=java.lang.reflect.Proxy.newProxyInstance(fill.getClassLoader(),new Class<?>[]{fill},(p,m,a)->{result.add(Arrays.toString(a));return null;});
        Class<?>[] args={int.class,int.class,int.class,int.class,int.class,int.class,int.class,int.class,fill};
        Object[] values=Arrays.copyOf(x,9);values[8]=callback;type.getMethod("draw",args).invoke(null,values);return result;
    }
    public static void main(String[] args) throws Exception {
        try(URLClassLoader old=new URLClassLoader(new URL[]{Path.of(args[0]).toUri().toURL()},ClassLoader.getPlatformClassLoader());URLClassLoader next=new URLClassLoader(new URL[]{Path.of(args[1]).toUri().toURL()},ClassLoader.getPlatformClassLoader())) {
            for(String v:args[2].split(",")) {String ns="au.magg.tabbuso."+(v.equals("1.21.11")?"":"v"+v.replace('.','_')+".");compare(old,next,ns);System.out.println("PARITY PASS "+v);}
        }
        System.out.println("PARITY_CHECKS="+checks);
    }
}

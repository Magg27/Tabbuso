import java.lang.reflect.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;

public final class Parity41 {
    static long checks;
    static final Class<?>[] NONE={};
    static void same(Object a,Object b) {
        checks++;
        if(!Objects.equals(a,b)) throw new AssertionError(a+" != "+b);
    }
    static Object result(Callable c) throws Exception {
        try{return c.run();}catch(InvocationTargetException e){Throwable t=e.getCause();return t.getClass().getName()+":"+t.getMessage();}
    }
    interface Callable {Object run() throws Exception;}
    record Side(ClassLoader loader,String ns) {
        Class<?> type(String name) throws Exception {return Class.forName(ns+name,true,loader);}
        Object make(String name,Class<?>[] types,Object...args) throws Exception {return type(name).getConstructor(types).newInstance(args);}
        Object stat(String name,String method,Class<?>[] types,Object...args) throws Exception {return type(name).getMethod(method,types).invoke(null,args);}
        Object values(Object setting) throws Exception{return stat("TabConfigFile","values",new Class<?>[]{type("TabSettings")},setting);}
        Object parse(Properties p) throws Exception{return stat("TabSettings","parse",new Class<?>[]{Properties.class},p);}
        Object solve(int count,int cell,int width,int height,float scale,int textWidth,int header,int footer,Object state,long now,boolean changed) throws Exception {
            Class<?> input=type("AdaptiveLayout$Input"), measure=type("AdaptiveLayout$Measure");
            Object i=input.getConstructor(int.class,int.class,int.class,int.class,float.class).newInstance(count,cell,width,height,scale);
            Constructor<?> ctor=type("AdaptiveLayout$Text").getConstructor(int.class,int.class,int.class);
            Object callback=java.lang.reflect.Proxy.newProxyInstance(loader,new Class<?>[]{measure},(p,m,a)->{
                int wrap=(int)a[0];
                int lines=(textWidth==0?0:1+(textWidth-1)/Math.max(1,wrap));
                return ctor.newInstance(Math.min(textWidth,wrap),header*lines,footer*lines);
            });
            if(state==null)return stat("AdaptiveLayout","solve",new Class<?>[]{input,measure},i,callback);
            return state.getClass().getMethod("select",input,measure,boolean.class,long.class).invoke(state,i,callback,changed,now);
        }
    }
    static Object call(Object o,String method,Class<?>[] types,Object...args) throws Exception{return o.getClass().getMethod(method,types).invoke(o,args);}
    static void values(Object a,Object b) throws Exception {
        same(a.toString(),b.toString());
        same(a.hashCode(),b.hashCode());
    }
    static Properties settings(Random r,int i) {
        Properties p=new Properties();
        p.setProperty("tabGuiScale",new String[]{"0","0.1","1.7","8","NaN","0.09","9"}[i%7]);
        p.setProperty("maxCount",Integer.toString(r.nextInt(65537)));
        p.setProperty("maxRows",Integer.toString(1+r.nextInt(1000)));
        p.setProperty("columns",Integer.toString(1+r.nextInt(100)));
        p.setProperty("layoutMode",new String[]{"ROWS","COLUMNS","ADAPTIVE"}[r.nextInt(3)]);
        p.setProperty("horizontal",new String[]{"LEFT","CENTER","RIGHT"}[r.nextInt(3)]);
        p.setProperty("vertical",new String[]{"TOP","CENTER","BOTTOM"}[r.nextInt(3)]);
        p.setProperty("positionX",new String[]{"-1","0","0.5","1"}[r.nextInt(4)]);
        p.setProperty("positionY",new String[]{"-1","0","0.5","1"}[r.nextInt(4)]);
        p.setProperty("customHeader","Header \u4e16\u754c\n"+i);
        p.setProperty("customFooter",i%3==0?"null":"Footer "+i);
        p.setProperty("autoFit",i%2==0?"true":"false");
        return p;
    }
    static void compare(Side a,Side b,Path temp) throws Exception {
        Random r=new Random(410);
        Class<?>[] ift={int.class,float.class}, ii={int.class,int.class}, i={int.class}, d={double.class};
        Class<?>[] bounds={int.class,int.class,int.class,int.class,int.class,float.class,float.class,float.class,float.class,float.class,boolean.class};
        Class<?>[] dirty={Object.class,List.class,Object.class,List.class,int.class,boolean.class};
        for(int j=0;j<48;j++) {
            Properties p=settings(r,j);
            Object x=result(()->a.parse(p)), y=result(()->b.parse(p));
            if(x instanceof String || y instanceof String){same(x,y);}else{
                same(a.values(x),b.values(y));same(x.toString(),y.toString());
                same(x.equals(a.parse(p)),y.equals(b.parse(p)));
                int screen=r.nextInt(10000), count=r.nextInt(70000);float content=r.nextFloat()*10000;
                same(call(x,"originX",ift,screen,content),call(y,"originX",ift,screen,content));
                same(call(x,"originY",ift,screen,content),call(y,"originY",ift,screen,content));
                same(call(x,"factor",d,(double)j/17),call(y,"factor",d,(double)j/17));
                same(call(x,"playerCount",i,count),call(y,"playerCount",i,count));
                same(result(()->call(x,"rowLimit",ii,count,count)),result(()->call(y,"rowLimit",ii,count,count)));
            }
            int width=1+r.nextInt(9000), height=1+r.nextInt(5000), scale=1+r.nextInt(6);
            float left=r.nextFloat()*width/scale, top=r.nextFloat()*height/scale;
            Object[] args={width,height,width/scale,height/scale,scale,left,top,left+r.nextFloat()*500,top+r.nextFloat()*300,0.1f+r.nextFloat()*8,j%5!=0};
            Object old=a.stat("TabCacheBounds","choose",bounds,args), next=b.stat("TabCacheBounds","choose",bounds,args);
            values(old,next);
            same(call(old,"fitsTextureLimit",i,4096),call(next,"fitsTextureLimit",i,4096));
            same(call(old,"attachmentBytes",NONE),call(next,"attachmentBytes",NONE));
            List<Integer> before=new ArrayList<>(), after=new ArrayList<>();
            for(int k=0;k<j%100;k++){before.add(k);after.add(r.nextInt(6)==0?-k:k);}
            if(j%4==0)after.add(-1);
            Object[] da={"old",before,j%7==0?"new":"old",after,1+j%32,j%11==0};
            old=a.stat("TabDirtyPlan","compare",dirty,da);next=b.stat("TabDirtyPlan","compare",dirty,da);
            values(old,next);
        }
        Object oldState=a.make("AdaptiveLayout",NONE), newState=b.make("AdaptiveLayout",NONE);
        for(int j=0;j<32;j++) {
            int count=r.nextInt(1201),cell=10+r.nextInt(140),width=320+r.nextInt(3500),height=240+r.nextInt(1900),text=r.nextInt(1000),header=r.nextInt(2),footer=r.nextInt(2);
            float scale=0.1f+r.nextFloat()*7.9f;
            Object old=a.solve(count,cell,width,height,scale,text,header,footer,null,0,false),next=b.solve(count,cell,width,height,scale,text,header,footer,null,0,false);
            values(old,next);
            old=a.solve(count,cell,width,height,scale,text,header,footer,oldState,j*100000000L,j%5==0);
            next=b.solve(count,cell,width,height,scale,text,header,footer,newState,j*100000000L,j%5==0);
            values(old,next);
            if(j%13==0){call(oldState,"reset",NONE);call(newState,"reset",NONE);}
        }
        Path p=temp.resolve("old.properties"),q=temp.resolve("new.properties");
        Files.deleteIfExists(p);Files.deleteIfExists(q);
        Object storeA=a.make("TabSettings$Store",new Class<?>[]{Path.class},p),storeB=b.make("TabSettings$Store",new Class<?>[]{Path.class},q);
        Class<?>[] lng={long.class};
        same(a.values(call(storeA,"current",lng,0L)),b.values(call(storeB,"current",lng,0L)));
        same(Files.readString(p),Files.readString(q));
        for(int j=0;j<5;j++){
            Properties props=settings(r,j%4);
            a.stat("TabConfigFile","save",new Class<?>[]{Path.class,Properties.class},p,props);
            b.stat("TabConfigFile","save",new Class<?>[]{Path.class,Properties.class},q,props);
            Properties pa=new Properties(),pb=new Properties();
            try(var reader=Files.newBufferedReader(p)){pa.load(reader);}try(var reader=Files.newBufferedReader(q)){pb.load(reader);}
            same(pa,pb);
            long now=(j+1)*2000000000L;
            same(a.values(call(storeA,"current",lng,now)),b.values(call(storeB,"current",lng,now)));
            Files.writeString(p,"tabGuiScale=NaN\n");Files.writeString(q,"tabGuiScale=NaN\n");
            same(a.values(call(storeA,"current",lng,now+1000000000L)),b.values(call(storeB,"current",lng,now+1000000000L)));
        }
        Files.deleteIfExists(p);Files.deleteIfExists(q);
    }
    public static void main(String[] args) throws Exception {
        Path temp=Files.createTempDirectory("tabbuso-parity41-");
        try(URLClassLoader old=new URLClassLoader(new URL[]{Path.of(args[0]).toUri().toURL()},ClassLoader.getPlatformClassLoader());URLClassLoader next=new URLClassLoader(new URL[]{Path.of(args[1]).toUri().toURL()},ClassLoader.getPlatformClassLoader())){
            for(String v:args[2].split(",")){
                String ns="au.magg.tabbuso."+(v.equals("1.21.11")?"":"v"+v.replace('.','_')+".");
                compare(new Side(old,ns),new Side(next,"au.magg.tabbuso.core."),temp);
                System.out.println("PARITY PASS "+v);
            }
        }finally{Files.deleteIfExists(temp.resolve("old.properties"));Files.deleteIfExists(temp.resolve("new.properties"));Files.deleteIfExists(temp);}
        System.out.println("PARITY_CHECKS="+checks);
    }
}

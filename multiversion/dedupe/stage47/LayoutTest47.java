import au.magg.tabbuso.core.*;
import java.util.*;
import java.net.*;
import java.io.*;
import java.lang.reflect.*;

public final class LayoutTest47 implements TabRendererLayout.Adapter {
    final ArrayList<Integer> h=new ArrayList<>(), f=new ArrayList<>();
    int grid, cw, gy, fy, th;
    float scale, ox, oy;
    final TabLayout layout=new TabLayout();
    final AdaptiveLayout adaptive=new AdaptiveLayout();
    final List<Integer> wraps=new ArrayList<>();
    public AdaptiveLayout.Text tabbusoMeasure(Object header,Object footer,int wrap){int a=header==null?0:(Integer)header,b=footer==null?0:(Integer)footer;return new AdaptiveLayout.Text(Math.max(Math.min(a,wrap),Math.min(b,wrap)),a==0?0:(a+wrap-1)/wrap,b==0?0:(b+wrap-1)/wrap);}
    @SuppressWarnings("unchecked") public int tabbusoLines(ArrayList<?> lines,Object text,int wrap){need(wrap>0);wraps.add(wrap);ArrayList<Integer> x=(ArrayList<Integer>)lines;x.clear();int n=text==null?0:(Integer)text;for(int left=n;left>0;left-=wrap)x.add(Math.min(left,wrap));return Math.min(n,wrap);}
    public void tabbusoGridWidth(int w){grid=w;}
    public void tabbusoGeometry(int cw,int gy,int fy,int th,float scale,float ox,float oy){this.cw=cw;this.gy=gy;this.fy=fy;this.th=th;this.scale=scale;this.ox=ox;this.oy=oy;}
    void reference(TabSettings settings,int available,int count,float preferredScale,Object headerText,Object footerText,boolean textChanged,long now,int width,int height,int cellWidth){
        boolean automatic=settings.layoutMode()==TabSettings.Mode.ADAPTIVE;
        AdaptiveLayout.Result fitted=null;
        if(automatic){fitted=adaptive.select(new AdaptiveLayout.Input(count,cellWidth,width,height,preferredScale),wrap->tabbusoMeasure(headerText,footerText,wrap),textChanged,now);layout.computeColumns(count,fitted.columns());}
        else layout.compute(count,settings.rowLimit(available,count));
        grid=layout.columns()==0?0:layout.columns()*(cellWidth+5)-5;
        int wrapWidth=automatic?fitted.wrapWidth():Math.max(1,Math.max(grid,(int)((width-8)/preferredScale)));
        int hw=tabbusoLines(h,headerText,wrapWidth),fw=tabbusoLines(f,footerText,wrapWidth);
        cw=Math.max(1,Math.max(grid,Math.max(hw,fw))+2);
        gy=h.isEmpty()?0:h.size()*9+1;
        fy=gy+layout.rows()*9+(count==0?0:1);
        th=Math.max(1,fy+f.size()*9+2);
        float fit=Math.min((width-4f)/cw,(height-8f)/th);
        scale=automatic?Math.min(fitted.scale(),fit):settings.autoFit()?Math.min(preferredScale,fit):preferredScale;
        ox=settings.originX(width,cw*scale);oy=settings.originY(height,th*scale);
    }
    List<Object> snapshot(){return Arrays.asList(grid,cw,gy,fy,th,scale,ox,oy,layout.columns(),layout.rows(),h,f,wraps);}
    static void need(boolean b){if(!b)throw new AssertionError();}
    static Object create(Class<?> c,Object...args)throws Exception{Constructor<?> k=c.getDeclaredConstructors()[0];k.setAccessible(true);return k.newInstance(args);}
    static int states(String baseline,String fixture)throws Exception{
        int cases=0;
        try(URLClassLoader old=new URLClassLoader(new URL[]{new File(baseline).toURI().toURL(),new File(fixture).toURI().toURL()},null);java.util.zip.ZipFile z=new java.util.zip.ZipFile(baseline)){
            for(java.util.zip.ZipEntry e:Collections.list(z.entries())){
                if(!e.getName().endsWith("/TabRenderer$GridGeometry.class"))continue;
                String base=e.getName().substring(0,e.getName().length()-"GridGeometry.class".length()).replace('/','.');
                Class<?> g=old.loadClass(base+"GridGeometry"),r=old.loadClass(base+"VisualRow"),f=old.loadClass(base+"VisualFrame");
                boolean legacy;try(InputStream in=z.getInputStream(e)){byte[] b=new byte[8];need(in.read(b)==8);legacy=b[7]==52;}
                Class<?> ng=Class.forName("au.magg.tabbuso.core.TabRendererState$"+(legacy?"Legacy":"")+"GridGeometry"),nr=Class.forName("au.magg.tabbuso.core.TabRendererState$"+(legacy?"Legacy":"")+"VisualRow"),nf=Class.forName("au.magg.tabbuso.core.TabRendererState$"+(legacy?"Legacy":"")+"VisualFrame");
                Class<?>[] rt=r.getDeclaredConstructors()[0].getParameterTypes();Object entry=create(rt[0]),skin=create(rt[5]);
                for(float a:new float[]{0f,-0f,1.25f,Float.NaN,Float.POSITIVE_INFINITY})for(int i=0;i<8;i++){
                    Object[] ga={i,2,33,34,5,6,7,a,0.5f,1f,i%2==0};Object og=create(g,ga),cg=create(ng,ga);need(og.equals(create(g,ga))&&cg.equals(create(ng,ga)));need(og.hashCode()==cg.hashCode()&&og.toString().equals(cg.toString()));Object[] changed=ga.clone();changed[0]=i+1;need(!og.equals(create(g,changed))&&!cg.equals(create(ng,changed)));
                    Object[] ra={entry,null,15,null,0,skin,0xffffffff,i};Object or=create(r,ra),cr=create(nr,ra);need(or.equals(create(r,ra))&&cr.equals(create(nr,ra)));need(or.hashCode()==cr.hashCode()&&or.toString().equals(cr.toString()));Object[] rb=ra.clone();rb[7]=i+1;need(!or.equals(create(r,rb))&&!cr.equals(create(nr,rb)));
                    Object of=create(f,og,Collections.singletonList(or)),cf=create(nf,cg,Collections.singletonList(cr));need(of.equals(create(f,create(g,ga),Collections.singletonList(create(r,ra))))&&cf.equals(create(nf,create(ng,ga),Collections.singletonList(create(nr,ra)))));need(of.hashCode()==cf.hashCode()&&of.toString().equals(cf.toString()));cases++;
                }
            }
        }
        return cases;
    }
    public static void main(String[] args)throws Exception{
        int cases=0;long now=1000000000L;
        for(TabSettings.Mode mode:TabSettings.Mode.values())for(int width:new int[]{160,320,1920})for(int height:new int[]{100,240,1080})for(int count:new int[]{0,1,80,372,1200})for(float scale:new float[]{0.1f,1f,3f})for(boolean fit:new boolean[]{true,false})for(int dec:new int[]{0,130,840}){
            Properties p=new Properties();p.setProperty("layoutMode",mode.name());p.setProperty("autoFit",Boolean.toString(fit));TabSettings s=TabSettings.parse(p);LayoutTest47 a=new LayoutTest47(),b=new LayoutTest47();Object header=dec==0?null:dec,footer=dec==0?null:dec/2;a.reference(s,Math.max(count,80),count,scale,header,footer,true,now,width,height,82);TabRendererLayout.update(b,s,Math.max(count,80),count,scale,header,footer,true,now,width,height,82,b.layout,b.adaptive,b.h,b.f);need(a.snapshot().equals(b.snapshot()));cases++;
        }
        System.out.println("LAYOUT_CASES="+cases);System.out.println("STATE_CASES="+states(args[0],args[1]));
    }
}

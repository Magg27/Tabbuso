package au.magg.tabbench;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class RegressionMath {
    public record Geometry(int count,int columns,int rows,int width,int height,int screenWidth,int screenHeight,float scale,float x,float y,double globalScale) {}
    public static List<String> check(Map<String,String> p,int population,Geometry g) {
        var errors=new ArrayList<String>();
        int max=Integer.parseInt(p.get("maxCount"));
        int count=Math.min(population,max==0?65536:max);
        if(g.count()!=count) errors.add("count expected="+count+" actual="+g.count());
        String mode=p.get("layoutMode");
        if(count>0) {
            if(g.columns()<1 || g.rows()<1 || (long)g.columns()*g.rows()<count || (long)(g.columns()-1)*g.rows()>=count || (long)(g.rows()-1)*g.columns()>=count) errors.add("invalid grid capacity");
            if(!mode.equals("ADAPTIVE")) {
                int limit=mode.equals("ROWS")?Integer.parseInt(p.get("maxRows")):ceil(count,Integer.parseInt(p.get("columns")));
                int cols=ceil(count,limit), rows=ceil(count,cols);
                if(g.columns()!=cols || g.rows()!=rows) errors.add("grid expected="+cols+"x"+rows+" actual="+g.columns()+"x"+g.rows());
            }
        }
        if(g.width()<1 || g.height()<1 || g.screenWidth()<=4 || g.screenHeight()<=8 || !Float.isFinite(g.scale()) || g.scale()<=0) { errors.add("invalid geometry"); return errors; }
        float requested=Float.parseFloat(p.get("tabGuiScale"));
        float preferred=requested==0?1:(float)(requested/g.globalScale());
        boolean fit=mode.equals("ADAPTIVE") || Boolean.parseBoolean(p.get("autoFit"));
        float maxFit=Math.min((g.screenWidth()-4f)/g.width(),(g.screenHeight()-8f)/g.height());
        if(mode.equals("ADAPTIVE")) {
            if(g.scale()>Math.min(preferred,maxFit)+0.0001f) errors.add("adaptive scale exceeds bounds");
        } else if(!near(g.scale(),fit?Math.min(preferred,maxFit):preferred)) errors.add("incorrect manual scale");
        float sx=g.screenWidth()-g.width()*g.scale(),sy=g.screenHeight()-g.height()*g.scale();
        float px=Float.parseFloat(p.get("positionX")),py=Float.parseFloat(p.get("positionY"));
        float x=px>=0?2+Math.max(0,sx-4)*px:switch(p.get("horizontal")){case "LEFT"->2;case "RIGHT"->sx-2;default->sx/2;};
        float y=py>=0?5+Math.max(0,sy-8)*py:switch(p.get("vertical")){case "TOP"->5;case "BOTTOM"->Math.max(5,sy-3);default->Math.max(5,sy/2);};
        if(!near(g.x(),x)||!near(g.y(),y)) errors.add("origin expected="+x+","+y+" actual="+g.x()+","+g.y());
        if(fit && (g.width()*g.scale()>g.screenWidth()-3.9f || g.height()*g.scale()>g.screenHeight()-7.9f)) errors.add("auto-fit overflow");
        return errors;
    }
    private static int ceil(int x,int y){return (x+y-1)/y;}
    private static boolean near(float a,float b){return Float.isFinite(a)&&Math.abs(a-b)<=0.01f;}
    private RegressionMath() {}
}

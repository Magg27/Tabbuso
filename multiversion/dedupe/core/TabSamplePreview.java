package au.magg.tabbuso.core;

public final class TabSamplePreview {
    public interface Adapter {
        int tabbusoSampleTextWidth();
        void tabbusoSampleTextWidth(int width);
        void tabbusoSampleFill(Object graphics,int x1,int y1,int x2,int y2,int color);
        void tabbusoSampleCenter(Object graphics,String text,int x,int y,int color);
        void tabbusoSampleText(Object graphics,String text,int x,int y,int color,boolean shadow);
    }
    private TabSamplePreview() {}
    public static AdaptiveLayout.Result select(Adapter adapter,TabSettings settings,AdaptiveLayout adaptive,int previousTextWidth,int width,int height,int count,int cell,float scale) {
        if(settings.layoutMode()==TabSettings.Mode.ADAPTIVE && width>4 && height>8) {
            int textWidth=adapter.tabbusoSampleTextWidth();
            AdaptiveLayout.Result result=adaptive.select(new AdaptiveLayout.Input(count,cell,width,height,scale),wrap->new AdaptiveLayout.Text(textWidth,1,1),previousTextWidth!=textWidth,System.nanoTime());
            adapter.tabbusoSampleTextWidth(textWidth);
            return result;
        }
        int limit=settings.layoutMode()==TabSettings.Mode.ADAPTIVE?Math.max(1,count):settings.rowLimit(80,count);
        int cols=Math.max(1,(count+limit-1)/limit),rows=(count+cols-1)/cols;
        int cw=cols*(cell+5)-3,ch=rows*9+24;
        if(settings.autoFit()) scale=Math.min(scale,Math.min((width-4f)/cw,(height-8f)/ch));
        return new AdaptiveLayout.Result(cols,rows,scale,0,cw,ch);
    }
    public static void draw(Adapter adapter,Object graphics,TabSettings settings,int count,int cell,int cols,int rows,int cw,int ch) {
        adapter.tabbusoSampleFill(graphics,0,0,cw,ch,0x90000000);
        adapter.tabbusoSampleCenter(graphics,"Sample player list",cw/2,2,0xff55ffff);
        for(int i=0;i<count;i++) {
            int cx=(cw-(cols*(cell+5)-5))/2+(i/rows)*(cell+5),cy=(settings.layoutMode()==TabSettings.Mode.ADAPTIVE?10:13)+(i%rows)*9;
            adapter.tabbusoSampleFill(graphics,cx,cy,cx+cell,cy+8,0x20ffffff);
            adapter.tabbusoSampleText(graphics,"Player_"+(i+1),cx+2,cy,0xffffffff,false);
            adapter.tabbusoSampleText(graphics,"|||",cx+65,cy,0xff55ff55,false);
        }
        adapter.tabbusoSampleCenter(graphics,"Offline preview",cw/2,ch-10,0xffbbbbbb);
    }
}

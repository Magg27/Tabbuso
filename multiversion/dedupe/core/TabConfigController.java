package au.magg.tabbuso.core;

import java.util.Properties;

public final class TabConfigController {
    public interface Widgets {
        void tabbusoSlider(String key,String label,int x,int y,int w,int h,int min,int max,boolean scale);
        void tabbusoField(String key,String label,int x,int y,int w,int h,int length);
        void tabbusoLabel(String text,int x,int y);
        void tabbusoButton(int action,String label,int x,int y,int w,int h,TabSettings.Mode mode);
        void tabbusoPanel(int x,int y,int w,int h);
    }
    private TabConfigController() {}
    public static void init(Widgets widgets,int width,int height,Properties draft) {
        int left=Math.max(96,Math.min(180,width/3));
        int x=8,w=left-12;
        int step=Math.max(10,Math.min(24,(height-54)/10));
        int h=Math.max(9,step-2),y=24;
        TabSettings.Mode mode=TabSettings.Mode.valueOf(draft.getProperty("layoutMode"));
        widgets.tabbusoButton(0,"Layout: "+mode,x,y,w,h,mode);
        int slot=1;
        widgets.tabbusoSlider("tabGuiScale",mode==TabSettings.Mode.ADAPTIVE?"Preferred scale":"GUI scale",x,y+step*slot++,w,h,0,80,true);
        if(mode==TabSettings.Mode.ROWS) widgets.tabbusoSlider("maxRows","Rows",x,y+step*slot++,w,h,1,Math.max(100,Integer.parseInt(draft.getProperty("maxRows"))),false);
        if(mode==TabSettings.Mode.COLUMNS) widgets.tabbusoSlider("columns","Columns",x,y+step*slot++,w,h,1,Math.max(20,Integer.parseInt(draft.getProperty("columns"))),false);
        if(mode==TabSettings.Mode.ADAPTIVE) widgets.tabbusoLabel("Automatic layout & fit",x,y+step*slot+++(h-9)/2);
        widgets.tabbusoField("maxCount","Max players (0 = all)",x,y+step*slot++,w,h,5);
        widgets.tabbusoField("customHeader","(blank = server)",x,y+step*slot++,w,h,32767);
        widgets.tabbusoField("customFooter","(blank = server)",x,y+step*slot++,w,h,32767);
        if(mode!=TabSettings.Mode.ADAPTIVE) widgets.tabbusoButton(1,"Auto fit: "+draft.getProperty("autoFit"),x,y+step*slot++,w,h,mode);
        widgets.tabbusoButton(2,"Reset position",x,y+step*slot,w,h,mode);
        int bottom=height-24,third=Math.max(24,(width-24)/3);
        widgets.tabbusoButton(3,"Reset all",8,bottom,third,20,mode);
        widgets.tabbusoButton(4,"Cancel",12+third,bottom,third,20,mode);
        widgets.tabbusoButton(5,"Save",16+third*2,bottom,third,20,mode);
        widgets.tabbusoPanel(left+8,24,Math.max(1,width-left-16),Math.max(1,height-72));
    }
}

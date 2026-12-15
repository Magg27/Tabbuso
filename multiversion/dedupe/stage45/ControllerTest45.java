import au.magg.tabbuso.core.*;
import java.util.*;

public final class ControllerTest45 implements TabConfigController.Widgets {
    final List<String> events=new ArrayList<>();
    static String row(Object... a){return Arrays.deepToString(a);}
    public void tabbusoSlider(String k,String l,int x,int y,int w,int h,int min,int max,boolean scale){events.add(row("slider",k,l,x,y,w,h,min,max,scale));}
    public void tabbusoField(String k,String l,int x,int y,int w,int h,int len){events.add(row("field",k,l,x,y,w,h,len));}
    public void tabbusoLabel(String l,int x,int y){events.add(row("label",l,x,y));}
    public void tabbusoButton(int action,String l,int x,int y,int w,int h,TabSettings.Mode mode){events.add(row("button",action,l,x,y,w,h,mode));}
    public void tabbusoPanel(int x,int y,int w,int h){events.add(row("panel",x,y,w,h));}
    void reference(int width,int height,Properties draft){
        int left=Math.max(96,Math.min(180,width/3)), x=8,w=left-12;
        int step=Math.max(10,Math.min(24,(height-54)/10)), h=Math.max(9,step-2), y=24;
        TabSettings.Mode mode=TabSettings.Mode.valueOf(draft.getProperty("layoutMode"));
        tabbusoButton(0,"Layout: "+mode,x,y,w,h,mode);
        int slot=1;
        tabbusoSlider("tabGuiScale",mode==TabSettings.Mode.ADAPTIVE?"Preferred scale":"GUI scale",x,y+step*slot++,w,h,0,80,true);
        if(mode==TabSettings.Mode.ROWS)tabbusoSlider("maxRows","Rows",x,y+step*slot++,w,h,1,Math.max(100,Integer.parseInt(draft.getProperty("maxRows"))),false);
        if(mode==TabSettings.Mode.COLUMNS)tabbusoSlider("columns","Columns",x,y+step*slot++,w,h,1,Math.max(20,Integer.parseInt(draft.getProperty("columns"))),false);
        if(mode==TabSettings.Mode.ADAPTIVE)tabbusoLabel("Automatic layout & fit",x,y+step*slot+++(h-9)/2);
        tabbusoField("maxCount","Max players (0 = all)",x,y+step*slot++,w,h,5);
        tabbusoField("customHeader","(blank = server)",x,y+step*slot++,w,h,32767);
        tabbusoField("customFooter","(blank = server)",x,y+step*slot++,w,h,32767);
        if(mode!=TabSettings.Mode.ADAPTIVE)tabbusoButton(1,"Auto fit: "+draft.getProperty("autoFit"),x,y+step*slot++,w,h,mode);
        tabbusoButton(2,"Reset position",x,y+step*slot,w,h,mode);
        int bottom=height-24,third=Math.max(24,(width-24)/3);
        tabbusoButton(3,"Reset all",8,bottom,third,20,mode);
        tabbusoButton(4,"Cancel",12+third,bottom,third,20,mode);
        tabbusoButton(5,"Save",16+third*2,bottom,third,20,mode);
        int px=left+8,py=24;
        tabbusoPanel(px,py,Math.max(1,width-px-8),Math.max(1,height-py-48));
    }
    public static void main(String[] args){
        int checks=0;
        for(int w:new int[]{1,80,95,96,287,288,320,539,540,960,1920})for(int h:new int[]{1,53,54,100,153,154,240,294,1080})for(TabSettings.Mode mode:TabSettings.Mode.values())for(int count:new int[]{1,20,100,101,1000})for(boolean fit:new boolean[]{false,true}){
            Properties p=new Properties();p.setProperty("layoutMode",mode.name());p.setProperty("maxRows",Integer.toString(count));p.setProperty("columns",Integer.toString(count));p.setProperty("autoFit",Boolean.toString(fit));ControllerTest45 old=new ControllerTest45(),next=new ControllerTest45();old.reference(w,h,p);TabConfigController.init(next,w,h,p);if(!old.events.equals(next.events))throw new AssertionError(old.events+" != "+next.events);checks++;
        }
        System.out.println("GUI_LAYOUT_CASES="+checks);
    }
}

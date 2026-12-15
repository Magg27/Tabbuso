package au.magg.tabbuso.v1_7_7;

import au.magg.tabbuso.core.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;

public final class TabConfigScreen extends Screen implements TabConfigController.Widgets, TabSamplePreview.Adapter {
    private final Screen parent;
    private final Path path=FabricLoader.getInstance().getConfigDir().resolve("tabbuso.properties");
    private Properties draft;
    private TabSettings valid;
    private TabRenderer preview;
    private String error="";
    private int panelX,panelY,panelW,panelH;
    private float viewX,viewY,zoom,bx,by,bw,bh;
    private boolean dragging,previewFailed;
    private double grabX,grabY;
    private final AdaptiveLayout sampleAdaptive=new AdaptiveLayout();
    private int sampleTextWidth=-1;
    private final ArrayList<Control> controls=new ArrayList<>();
    private final ArrayList<Field> fields=new ArrayList<>();
    private final ArrayList<Label> captions=new ArrayList<>();
    private Control activeSlider;
    private Field focusedField;

    private static final class Label {
        final String text;
        final int x,y;
        Label(String text,int x,int y){this.text=text;this.x=x;this.y=y;}
    }
    private static class Control {
        final int action,x,y,w,h,min,max;
        final String key,label;
        final boolean scale;
        Control(int action,String key,String label,int x,int y,int w,int h,int min,int max,boolean scale){this.action=action;this.key=key;this.label=label;this.x=x;this.y=y;this.w=w;this.h=h;this.min=min;this.max=max;this.scale=scale;}
        boolean contains(double mx,double my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    }
    private static final class Field {
        final String key;
        final TextFieldWidget widget;
        final int x,y,w,h;
        Field(String key,TextFieldWidget widget,int x,int y,int w,int h){this.key=key;this.widget=widget;this.x=x;this.y=y;this.w=w;this.h=h;}
        boolean contains(double mx,double my){return mx>=x&&mx<x+w&&my>=y&&my<y+h;}
    }

    public TabConfigScreen(Screen parent){this.parent=parent;valid=new TabSettings.Store(path).current(System.nanoTime());draft=TabConfigFile.values(valid);}
    @Override public void method_21947(){dragging=false;activeSlider=null;focusedField=null;controls.clear();fields.clear();captions.clear();TabConfigController.init(this,field_22535,field_22536,draft);}
    @Override public void tabbusoSlider(String key,String label,int x,int y,int w,int h,int min,int max,boolean scale){controls.add(new Control(-1,key,label,x,y,w,h,min,max,scale));}
    @Override public void tabbusoField(String key,String label,int x,int y,int w,int h,int length){
        int labelWidth=Math.min(65,w/2);
        tabbusoLabel(key.equals("maxCount")?"Max players":key.equals("customHeader")?"Header":"Footer",x,y+(h-9)/2);
        TextFieldWidget widget=LegacyEditBoxFactory.create(fields.size(),Minecraft.getInstance().font,x+labelWidth,y,w-labelWidth,h,label);
        widget.setMaxLength(length);widget.setText(draft.getProperty(key));
        fields.add(new Field(key,widget,x+labelWidth,y,w-labelWidth,h));
    }
    @Override public void tabbusoLabel(String text,int x,int y){captions.add(new Label(text,x,y));}
    @Override public void tabbusoButton(int action,String label,int x,int y,int w,int h,TabSettings.Mode mode){controls.add(new Control(action,null,label,x,y,w,h,0,0,false));}
    @Override public void tabbusoPanel(int x,int y,int w,int h){panelX=x;panelY=y;panelW=w;panelH=h;}
    private void sync(){for(Field f:fields){String v=f.widget.getText();if(!v.equals(draft.getProperty(f.key))){draft.setProperty(f.key,v);error="";}}}
    private void focus(Field selected){focusedField=selected;for(Field f:fields)f.widget.setFocused(f==selected);}
    private void amount(Control c,double mx){double fraction=Math.max(0,Math.min(1,(mx-c.x-4)/Math.max(1,c.w-8)));int n=(int)Math.round(c.min+fraction*(c.max-c.min));draft.setProperty(c.key,c.scale?Float.toString(n/10f):Integer.toString(n));error="";}
    private String label(Control c){
        if(c.action==1)return "Auto fit: "+draft.getProperty("autoFit");
        if(c.action!=-1)return c.label;
        int n=(int)Math.round(Double.parseDouble(draft.getProperty(c.key))*(c.scale?10:1));
        return c.label+": "+(c.scale?(n==0?"Default":Float.toString(n/10f)):Integer.toString(n));
    }
    private void action(Control c){
        sync();
        switch(c.action){
            case 0: TabSettings.Mode mode=TabSettings.Mode.valueOf(draft.getProperty("layoutMode"));TabSettings.Mode[] modes=TabSettings.Mode.values();draft.setProperty("layoutMode",modes[(mode.ordinal()+1)%modes.length].name());sampleAdaptive.reset();method_21947();break;
            case 1: draft.setProperty("autoFit",Boolean.toString(!Boolean.parseBoolean(draft.getProperty("autoFit"))));break;
            case 2: draft.setProperty("positionX","-1");draft.setProperty("positionY","-1");draft.setProperty("horizontal","CENTER");draft.setProperty("vertical","TOP");break;
            case 3: draft=TabConfigFile.values(TabSettings.DEFAULT);error="";sampleAdaptive.reset();method_21947();break;
            case 4: closeScreen();break;
            case 5: save();break;
            default: throw new IllegalStateException("Unknown control");
        }
    }
    private void save(){try{sync();TabConfigFile.save(path,draft);closeScreen();}catch(Exception e){error=e.getMessage()==null?"Unable to save settings":e.getMessage();}}
    private void closeScreen(){Minecraft.getInstance().setScreen(parent);}
    @Override public void method_21933(){if(preview!=null){preview.invalidate();preview=null;}dragging=false;activeSlider=null;}
    @Override public boolean method_21940(){return false;}
    @Override public void method_21936(){for(Field f:fields)f.widget.tick();sync();}
    private boolean inside(double x,double y){return x>=viewX&&x<=viewX+field_22535*zoom&&y>=viewY&&y<=viewY+field_22536*zoom&&x>=bx&&x<=bx+bw&&y>=by&&y<=by+bh;}
    @Override public void method_21926(int mx,int my,int button){
        if(button!=0){super.method_21926(mx,my,button);return;}
        for(Field f:fields)if(f.contains(mx,my)){focus(f);f.widget.mouseClicked(mx,my,button);return;}
        focus(null);sync();
        for(Control c:controls)if(c.contains(mx,my)){if(c.action==-1){activeSlider=c;amount(c,mx);}else action(c);return;}
        if(zoom>0&&inside(mx,my)){dragging=true;grabX=mx-bx;grabY=my-by;return;}
        super.method_21926(mx,my,button);
    }
    @Override public void method_21927(int mx,int my,int button,long elapsed){
        if(activeSlider!=null&&button==0){amount(activeSlider,mx);return;}
        if(dragging&&button==0&&zoom>0){float px=TabSettings.dragCoordinate((float)((mx-grabX-viewX)/zoom),field_22535-bw/zoom-4,2);float py=TabSettings.dragCoordinate((float)((my-grabY-viewY)/zoom),field_22536-bh/zoom-8,5);draft.setProperty("positionX",Float.toString(px));draft.setProperty("positionY",Float.toString(py));return;}
        super.method_21927(mx,my,button,elapsed);
    }
    @Override public void method_21935(int mx,int my,int button){if(button==0&&(dragging||activeSlider!=null)){dragging=false;activeSlider=null;return;}super.method_21935(mx,my,button);}
    @Override public void method_21924(char value,int key){
        if(key==org.lwjgl.input.Keyboard.KEY_ESCAPE){closeScreen();return;}
        if(key==org.lwjgl.input.Keyboard.KEY_TAB&&!fields.isEmpty()){boolean shift=org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_LSHIFT)||org.lwjgl.input.Keyboard.isKeyDown(org.lwjgl.input.Keyboard.KEY_RSHIFT);int next=focusedField==null?0:Math.floorMod(fields.indexOf(focusedField)+(shift?-1:1),fields.size());focus(fields.get(next));return;}
        if(focusedField!=null&&focusedField.widget.keyPressed(value,key)){sync();return;}
        super.method_21924(value,key);
    }
    @Override public int tabbusoSampleTextWidth(){net.minecraft.client.gui.Font f=Minecraft.getInstance().font;return Math.max(f.width("Sample player list"),f.width("Offline preview"));}
    @Override public void tabbusoSampleTextWidth(int width){sampleTextWidth=width;}
    @Override public void tabbusoSampleFill(Object graphics,int x1,int y1,int x2,int y2,int color){((LegacyGraphics)graphics).paint(x1,y1,x2,y2,color);}
    @Override public void tabbusoSampleCenter(Object graphics,String text,int x,int y,int color){((LegacyGraphics)graphics).center(Minecraft.getInstance().font,text,x,y,color);}
    @Override public void tabbusoSampleText(Object graphics,String text,int x,int y,int color,boolean shadow){((LegacyGraphics)graphics).drawString(Minecraft.getInstance().font,text,x,y,color,shadow);}
    private void sample(LegacyGraphics g,TabSettings settings){
        int count=settings.playerCount(80),cell=82;
        float scale=settings.factor(LegacyWindow.get(Minecraft.getInstance()).getGuiScale());
        AdaptiveLayout.Result r=TabSamplePreview.select(this,settings,sampleAdaptive,sampleTextWidth,field_22535,field_22536,count,cell,scale);
        scale=r.scale();int cw=r.width(),ch=r.height();float x=settings.originX(field_22535,cw*scale),y=settings.originY(field_22536,ch*scale);
        bx=viewX+x*zoom;by=viewY+y*zoom;bw=cw*scale*zoom;bh=ch*scale*zoom;
        LegacyGraphics.Pose m=g.pose();m.pushPose();try{m.translate(x,y,0f);m.scale(scale,scale,1f);TabSamplePreview.draw(this,g,settings,count,cell,r.columns(),r.rows(),cw,ch);}finally{m.popPose();}
    }
    @Override public void method_21925(int mx,int my,float delta){
        sync();Minecraft mc=Minecraft.getInstance();net.minecraft.client.gui.Font font=mc.font;LegacyGraphics g=new LegacyGraphics();
        g.paint(0,0,field_22535,field_22536,0xf0181818);g.center(font,"Tabbuso Settings",field_22535/2,8,0xffffffff);
        zoom=Math.min(panelW/(float)Math.max(1,field_22535),panelH/(float)Math.max(1,field_22536));viewX=panelX+(panelW-field_22535*zoom)/2;viewY=panelY+(panelH-field_22536*zoom)/2;
        g.paint((int)viewX,(int)viewY,(int)(viewX+field_22535*zoom),(int)(viewY+field_22536*zoom),0xff39454b);
        try{valid=TabSettings.parse(draft);}catch(IllegalArgumentException ignored){}
        g.enableTabScissor((int)viewX,(int)viewY,(int)(viewX+field_22535*zoom),(int)(viewY+field_22536*zoom));LegacyGraphics.Pose m=g.pose();m.pushPose();boolean live=false;
        try{
            m.translate(viewX,viewY,0f);m.scale(zoom,zoom,1f);
            if(!previewFailed&&mc.level!=null&&mc.getConnection()!=null){try{if(preview==null)preview=new TabRenderer(mc,(graphics,w,x,y,entry)->graphics.ping(w,x,y,entry.field_1680));net.minecraft.world.scores.Scoreboard board=mc.level.getScoreboard();if(preview.prepareWithSettings(g,g.guiWidth(),board,board.getDisplayObjective(0),null,null,null,valid)){preview.drawPreview(g);bx=viewX+preview.previewX()*zoom;by=viewY+preview.previewY()*zoom;bw=preview.previewWidth()*zoom;bh=preview.previewHeight()*zoom;live=true;}}catch(RuntimeException|LinkageError e){previewFailed=true;org.apache.logging.log4j.LogManager.getLogger("Tabbuso").warn("Live preview unavailable; using sample",e);}}
            if(!live)sample(g,valid);
        }finally{m.popPose();g.disableTabScissor();}
        g.center(font,live?"Live preview - drag the tab":"Sample preview - drag the tab",panelX+panelW/2,panelY+panelH+3,0xffbbbbbb);
        if(!error.isEmpty())g.center(font,font.trimToWidth(error,field_22535-12),field_22535/2,field_22536-35,0xffff7777);
        for(Label l:captions)g.drawString(font,l.text,l.x,l.y,0xffdddddd,false);
        for(Control c:controls){boolean hover=c.contains(mx,my);g.paint(c.x,c.y,c.x+c.w,c.y+c.h,hover?0xffa0a0b0:0xff666666);g.paint(c.x+1,c.y+1,c.x+c.w-1,c.y+c.h-1,hover?0xff55557a:0xff333333);if(c.action==-1){double value=Double.parseDouble(draft.getProperty(c.key))*(c.scale?10:1);int knob=c.x+(int)Math.round(Math.max(0,Math.min(1,(value-c.min)/Math.max(1,c.max-c.min)))*(c.w-8));g.paint(knob,c.y+1,knob+8,c.y+c.h-1,0xff909090);}g.center(font,label(c),c.x+c.w/2,c.y+(c.h-8)/2,0xffffffff);}
        for(Field f:fields)f.widget.render();
    }
}

package au.magg.tabbuso;

import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class TabConfigScreen extends Screen {
    private final Screen parent;
    private final Path path = FabricLoader.getInstance().getConfigDir().resolve("tabbuso.properties");
    private Properties draft;
    private TabSettings valid;
    private TabRenderer preview;
    private String error = "";
    private int panelX, panelY, panelW, panelH;
    private float viewX, viewY, zoom, bx, by, bw, bh;
    private boolean dragging, previewFailed;
    private double grabX, grabY;
    private Button modeButton;
    private record Label(String text,int x,int y) {}
    private final java.util.ArrayList<Label> labels=new java.util.ArrayList<>();

    public TabConfigScreen(Screen parent) {
        super(Component.literal("Tabbuso Settings"));
        this.parent = parent;
        valid = new TabSettings.Store(path).current(System.nanoTime());
        draft = TabConfigFile.values(valid);
    }

    private void slider(String key, String label, int x, int y, int w, int h, int min, int max, boolean scale, String mode) {
        double initial = Double.parseDouble(draft.getProperty(key)) * (scale ? 10 : 1);
        addRenderableWidget(new AbstractSliderButton(x, y, w, h, Component.empty(), (initial - min) / (max - min)) {
            private int amount() { return (int)Math.round(min + value * (max - min)); }
            @Override protected void updateMessage() {
                int n = amount();
                setMessage(Component.literal(label + ": " + (scale ? (n == 0 ? "Default" : Float.toString(n / 10f)) : Integer.toString(n))));
            }
            @Override protected void applyValue() {
                draft.setProperty(key, scale ? Float.toString(amount() / 10f) : Integer.toString(amount()));
                if (mode != null) {
                    draft.setProperty("layoutMode", mode);
                    if (modeButton != null) modeButton.setMessage(Component.literal("Layout: " + mode));
                }
                error = "";
            }
            { updateMessage(); }
        });
    }

    private void field(String key, String label, int x, int y, int w, int h, int length) {
        int labelWidth=Math.min(65,w/2);
        labels.add(new Label(key.equals("maxCount") ? "Max players" : key.equals("customHeader") ? "Header" : "Footer",x,y+(h-9)/2));
        var field = new EditBox(font, x+labelWidth, y, w-labelWidth, h, Component.literal(label));
        field.setMaxLength(length);
        field.setValue(draft.getProperty(key));
        field.setHint(Component.literal(label));
        field.setResponder(value -> { draft.setProperty(key, value); error = ""; });
        addRenderableWidget(field);
    }

    private Button button(String label, int x, int y, int w, int h, Button.OnPress action) {
        return addRenderableWidget(Button.builder(Component.literal(label), action).bounds(x, y, w, h).build());
    }

    @Override protected void init() {
        dragging = false;
        labels.clear();
        int left = Math.max(96, Math.min(180, width / 3));
        int x = 8, w = left - 12;
        int step = Math.max(10, Math.min(24, (height - 54) / 10));
        int h = Math.max(9, step - 2), y = 24;
        modeButton = button("Layout: " + draft.getProperty("layoutMode"), x, y, w, h, b -> {
            var modes = TabSettings.Mode.values();
            var next = modes[(TabSettings.Mode.valueOf(draft.getProperty("layoutMode")).ordinal() + 1) % modes.length];
            draft.setProperty("layoutMode", next.name()); b.setMessage(Component.literal("Layout: " + next));
        });
        slider("tabGuiScale", "GUI scale", x, y+step, w,h,0,80,true,null);
        slider("maxRows", "Rows", x,y+step*2,w,h,1,Math.max(100,Integer.parseInt(draft.getProperty("maxRows"))),false,"ROWS");
        slider("columns", "Columns", x,y+step*3,w,h,1,Math.max(20,Integer.parseInt(draft.getProperty("columns"))),false,"COLUMNS");
        slider("adaptiveDivisor", "Adaptive divisor", x,y+step*4,w,h,1,100,false,"ADAPTIVE");
        field("maxCount", "Max players (0 = all)", x,y+step*5,w,h,5);
        field("customHeader", "Header (blank = server)", x,y+step*6,w,h,32767);
        field("customFooter", "Footer (blank = server)", x,y+step*7,w,h,32767);
        button("Auto fit: " + draft.getProperty("autoFit"), x,y+step*8,w,h,b -> {
            String next = Boolean.toString(!Boolean.parseBoolean(draft.getProperty("autoFit")));
            draft.setProperty("autoFit",next); b.setMessage(Component.literal("Auto fit: " + next));
        });
        button("Reset position",x,y+step*9,w,h,b -> {
            draft.setProperty("positionX","-1"); draft.setProperty("positionY","-1");
            draft.setProperty("horizontal","CENTER"); draft.setProperty("vertical","TOP");
        });
        int bottom = height - 24, third = Math.max(24,(width-24)/3);
        button("Reset all",8,bottom,third,20,b -> { draft=TabConfigFile.values(TabSettings.DEFAULT); error=""; rebuildWidgets(); });
        button("Cancel",12+third,bottom,third,20,b -> onClose());
        button("Save",16+third*2,bottom,third,20,b -> save());
        panelX=left+8; panelY=24; panelW=Math.max(1,width-panelX-8); panelH=Math.max(1,height-panelY-48);
    }

    private void save() {
        try { TabConfigFile.save(path,draft); onClose(); }
        catch (Exception e) { error=e.getMessage()==null ? "Unable to save settings" : e.getMessage(); }
    }

    @Override public void onClose() { Minecraft.getInstance().setScreen(parent); }

    @Override public void removed() {
        if (preview != null) { preview.invalidate(); preview=null; }
        dragging=false;
    }

    @Override public boolean isPauseScreen() { return false; }

    private boolean inside(double x,double y) {
        return x>=viewX && x<=viewX+width*zoom && y>=viewY && y<=viewY+height*zoom && x>=bx && x<=bx+bw && y>=by && y<=by+bh;
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (e.button()==0 && zoom>0 && inside(e.x(),e.y())) {
            dragging=true; grabX=e.x()-bx; grabY=e.y()-by; return true;
        }
        return super.mouseClicked(e,doubleClick);
    }

    @Override public boolean mouseDragged(MouseButtonEvent e,double dx,double dy) {
        if (dragging && e.button()==0 && zoom>0) {
            float px=TabSettings.dragCoordinate((float)((e.x()-grabX-viewX)/zoom),width-bw/zoom-4,2);
            float py=TabSettings.dragCoordinate((float)((e.y()-grabY-viewY)/zoom),height-bh/zoom-8,5);
            draft.setProperty("positionX",Float.toString(px)); draft.setProperty("positionY",Float.toString(py));
            return true;
        }
        return super.mouseDragged(e,dx,dy);
    }

    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if (dragging && e.button()==0) { dragging=false; return true; }
        return super.mouseReleased(e);
    }

    private void sample(GuiGraphics g, TabSettings s) {
        int count=s.playerCount(80), limit=s.rowLimit(80,count), cols=Math.max(1,(count+limit-1)/limit), rows=(count+cols-1)/cols;
        int cell=82, cw=cols*(cell+5)-3, ch=rows*9+24;
        float scale=s.factor(Minecraft.getInstance().getWindow().getGuiScale());
        if (s.autoFit()) scale=Math.min(scale,Math.min((width-4f)/cw,(height-8f)/ch));
        float x=s.originX(width,cw*scale), y=s.originY(height,ch*scale);
        bx=viewX+x*zoom; by=viewY+y*zoom; bw=cw*scale*zoom; bh=ch*scale*zoom;
        var m=g.pose(); m.pushMatrix();
        try {
            m.translate(x,y); m.scale(scale,scale);
            g.fill(0,0,cw,ch,0x90000000);
            g.drawCenteredString(font,"Sample player list",cw/2,2,0xff55ffff);
            for(int i=0;i<count;i++) {
                int cx=1+(i/rows)*(cell+5), cy=13+(i%rows)*9;
                g.fill(cx,cy,cx+cell,cy+8,0x20ffffff);
                g.drawString(font,"Player_"+(i+1),cx+2,cy,0xffffffff,false);
                g.drawString(font,"|||",cx+65,cy,0xff55ff55,false);
            }
            g.drawCenteredString(font,"Offline preview",cw/2,ch-10,0xffbbbbbb);
        } finally { m.popMatrix(); }
    }

    @Override public void render(GuiGraphics g,int mx,int my,float delta) {
        g.fill(0,0,width,height,0xf0181818);
        g.drawCenteredString(font,title,width/2,8,0xffffffff);
        zoom=Math.min(panelW/(float)Math.max(1,width),panelH/(float)Math.max(1,height));
        viewX=panelX+(panelW-width*zoom)/2; viewY=panelY+(panelH-height*zoom)/2;
        g.fill((int)viewX,(int)viewY,(int)(viewX+width*zoom),(int)(viewY+height*zoom),0xff39454b);
        try { valid=TabSettings.parse(draft); } catch(IllegalArgumentException ignored) {}
        g.enableScissor((int)viewX,(int)viewY,(int)(viewX+width*zoom),(int)(viewY+height*zoom));
        var m=g.pose(); m.pushMatrix();
        boolean live=false;
        try {
            m.translate(viewX,viewY); m.scale(zoom,zoom);
            var mc=Minecraft.getInstance();
            if (!previewFailed && mc.level!=null && mc.getConnection()!=null) {
                try {
                    var access=(TabPreviewAccess)(Object)mc.gui.getTabList();
                    if(preview==null) preview=access.tabbuso$createPreview();
                    if(access.tabbuso$preparePreview(preview,g,valid)) {
                        preview.drawPreview(g);
                        bx=viewX+preview.previewX()*zoom; by=viewY+preview.previewY()*zoom;
                        bw=preview.previewWidth()*zoom; bh=preview.previewHeight()*zoom; live=true;
                    }
                } catch(RuntimeException|LinkageError e) {
                    previewFailed=true;
                    org.slf4j.LoggerFactory.getLogger("Tabbuso").warn("Live preview unavailable; using sample",e);
                }
            }
            if(!live) sample(g,valid);
        } finally { m.popMatrix(); g.disableScissor(); }
        g.drawCenteredString(font,live?"Live preview - drag the tab":"Sample preview - drag the tab",panelX+panelW/2, panelY+panelH+3,0xffbbbbbb);
        if(!error.isEmpty()) g.drawCenteredString(font,font.plainSubstrByWidth(error,width-12),width/2,height-35,0xffff7777);
        for(var label:labels) g.drawString(font,label.text(),label.x(),label.y(),0xffdddddd,false);
        super.render(g,mx,my,delta);
    }
}

package au.magg.tabbuso.v1_16_1;

import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import au.magg.tabbuso.v1_16_1.LegacyGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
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
    private final AdaptiveLayout sampleAdaptive = new AdaptiveLayout();
    private int sampleTextWidth = -1;
    private static final class Label {
        private final String text;
        private final int x;
        private final int y;
        public Label(String text,int x,int y) { this.text = text; this.x = x; this.y = y; }
        public String text() { return text; }
        public int x() { return x; }
        public int y() { return y; }
        @Override public boolean equals(Object other) { if (this == other) return true; if (!(other instanceof Label)) return false; Label that = (Label)other; return java.util.Objects.equals(text, that.text) && x == that.x && y == that.y; }
        @Override public int hashCode() { return java.util.Objects.hash(text, x, y); }
        @Override public String toString() { return "Label[" + "text=" + text + ", " + "x=" + x + ", " + "y=" + y + "]"; }
}
    private final java.util.ArrayList<Label> labels=new java.util.ArrayList<>();

    public TabConfigScreen(Screen parent) {
        super(new net.minecraft.network.chat.TextComponent("Tabbuso Settings"));
        this.parent = parent;
        valid = new TabSettings.Store(path).current(System.nanoTime());
        draft = TabConfigFile.values(valid);
    }

    private void slider(String key, String label, int x, int y, int w, int h, int min, int max, boolean scale) {
        double initial = Double.parseDouble(draft.getProperty(key)) * (scale ? 10 : 1);
        addButton(new AbstractSliderButton(x, y, w, h, new net.minecraft.network.chat.TextComponent(""), (initial - min) / (max - min)) {
            private int amount() { return (int)Math.round(min + value * (max - min)); }
            @Override protected void updateMessage() {
                int n = amount();
                setMessage(new net.minecraft.network.chat.TextComponent(label + ": " + (scale ? (n == 0 ? "Default" : Float.toString(n / 10f)) : Integer.toString(n))));
            }
            @Override protected void applyValue() {
                draft.setProperty(key, scale ? Float.toString(amount() / 10f) : Integer.toString(amount()));
                error = "";
            }
            { updateMessage(); }
        });
    }

    private void field(String key, String label, int x, int y, int w, int h, int length) {
        int labelWidth=Math.min(65,w/2);
        labels.add(new Label(key.equals("maxCount") ? "Max players" : key.equals("customHeader") ? "Header" : "Footer",x,y+(h-9)/2));
        EditBox field = new EditBox(font, x+labelWidth, y, w-labelWidth, h, new net.minecraft.network.chat.TextComponent(label));
        field.setMaxLength(length);
        field.setValue(draft.getProperty(key));
        field.setResponder(value -> { draft.setProperty(key, value); error = ""; });
        addButton(field);
    }

    private Button button(String label, int x, int y, int w, int h, Button.OnPress action) {
        return addButton(new Button(x,y,w,h,new net.minecraft.network.chat.TextComponent(label),action));
    }

    @Override protected void init() {
        dragging = false;
        labels.clear();
        int left = Math.max(96, Math.min(180, width / 3));
        int x = 8, w = left - 12;
        int step = Math.max(10, Math.min(24, (height - 54) / 10));
        int h = Math.max(9, step - 2), y = 24;
        TabSettings.Mode mode = TabSettings.Mode.valueOf(draft.getProperty("layoutMode"));
        button("Layout: " + mode, x, y, w, h, b -> {
            TabSettings.Mode[] modes = TabSettings.Mode.values();
            TabSettings.Mode next = modes[(mode.ordinal() + 1) % modes.length];
            draft.setProperty("layoutMode", next.name());
            sampleAdaptive.reset();
            buttons.clear(); children.clear(); init();
        });
        int slot = 1;
        slider("tabGuiScale", mode == TabSettings.Mode.ADAPTIVE ? "Preferred scale" : "GUI scale", x,y+step*slot++,w,h,0,80,true);
        if (mode == TabSettings.Mode.ROWS) slider("maxRows", "Rows", x,y+step*slot++,w,h,1,Math.max(100,Integer.parseInt(draft.getProperty("maxRows"))),false);
        if (mode == TabSettings.Mode.COLUMNS) slider("columns", "Columns", x,y+step*slot++,w,h,1,Math.max(20,Integer.parseInt(draft.getProperty("columns"))),false);
        if (mode == TabSettings.Mode.ADAPTIVE) labels.add(new Label("Automatic layout & fit",x,y+step*slot+++(h-9)/2));
        field("maxCount", "Max players (0 = all)", x,y+step*slot++,w,h,5);
        field("customHeader", "(blank = server)", x,y+step*slot++,w,h,32767);
        field("customFooter", "(blank = server)", x,y+step*slot++,w,h,32767);
        if (mode != TabSettings.Mode.ADAPTIVE) button("Auto fit: " + draft.getProperty("autoFit"), x,y+step*slot++,w,h,b -> {
            String next = Boolean.toString(!Boolean.parseBoolean(draft.getProperty("autoFit")));
            draft.setProperty("autoFit",next); b.setMessage(new net.minecraft.network.chat.TextComponent("Auto fit: " + next));
        });
        button("Reset position",x,y+step*slot,w,h,b -> {
            draft.setProperty("positionX","-1"); draft.setProperty("positionY","-1");
            draft.setProperty("horizontal","CENTER"); draft.setProperty("vertical","TOP");
        });
        int bottom = height - 24, third = Math.max(24,(width-24)/3);
        button("Reset all",8,bottom,third,20,b -> { draft=TabConfigFile.values(TabSettings.DEFAULT); error=""; buttons.clear(); children.clear(); init(); });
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

    @Override public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button==0 && zoom>0 && inside(mouseX,mouseY)) {
            dragging=true; grabX=mouseX-bx; grabY=mouseY-by; return true;
        }
        return super.mouseClicked(mouseX,mouseY,button);
    }

    @Override public boolean mouseDragged(double mouseX,double mouseY,int button,double dx,double dy) {
        if (dragging && button==0 && zoom>0) {
            float px=TabSettings.dragCoordinate((float)((mouseX-grabX-viewX)/zoom),width-bw/zoom-4,2);
            float py=TabSettings.dragCoordinate((float)((mouseY-grabY-viewY)/zoom),height-bh/zoom-8,5);
            draft.setProperty("positionX",Float.toString(px)); draft.setProperty("positionY",Float.toString(py));
            return true;
        }
        return super.mouseDragged(mouseX,mouseY,button,dx,dy);
    }

    @Override public boolean mouseReleased(double mouseX,double mouseY,int button) {
        if (dragging && button==0) { dragging=false; return true; }
        return super.mouseReleased(mouseX,mouseY,button);
    }

    private void sample(LegacyGraphics g, TabSettings s) {
        int count=s.playerCount(80), cell=82, cols, rows, cw, ch;
        float scale=s.factor(Minecraft.getInstance().getWindow().getGuiScale());
        if (s.layoutMode() == TabSettings.Mode.ADAPTIVE && width > 4 && height > 8) {
            int textWidth=Math.max(font.width("Sample player list"),font.width("Offline preview"));
            AdaptiveLayout.Result fitted=sampleAdaptive.select(new AdaptiveLayout.Input(count,cell,width,height,scale), wrap -> new AdaptiveLayout.Text(textWidth,1,1), sampleTextWidth != textWidth, System.nanoTime());
            sampleTextWidth=textWidth;
            cols=fitted.columns(); rows=fitted.rows(); cw=fitted.width(); ch=fitted.height(); scale=fitted.scale();
        } else {
            int limit=s.layoutMode()==TabSettings.Mode.ADAPTIVE ? Math.max(1,count) : s.rowLimit(80,count);
            cols=Math.max(1,(count+limit-1)/limit); rows=(count+cols-1)/cols;
            cw=cols*(cell+5)-3; ch=rows*9+24;
            if (s.autoFit()) scale=Math.min(scale,Math.min((width-4f)/cw,(height-8f)/ch));
        }
        float x=s.originX(width,cw*scale), y=s.originY(height,ch*scale);
        bx=viewX+x*zoom; by=viewY+y*zoom; bw=cw*scale*zoom; bh=ch*scale*zoom;
        com.mojang.blaze3d.vertex.PoseStack m=g.pose(); m.pushPose();
        try {
            m.translate(x,y,0f); m.scale(scale,scale,1f);
            g.fill(0,0,cw,ch,0x90000000);
            g.drawCenteredString(font,"Sample player list",cw/2,2,0xff55ffff);
            for(int i=0;i<count;i++) {
                int cx=(cw-(cols*(cell+5)-5))/2+(i/rows)*(cell+5), cy=(s.layoutMode()==TabSettings.Mode.ADAPTIVE ? 10 : 13)+(i%rows)*9;
                g.fill(cx,cy,cx+cell,cy+8,0x20ffffff);
                g.drawString(font,"Player_"+(i+1),cx+2,cy,0xffffffff,false);
                g.drawString(font,"|||",cx+65,cy,0xff55ff55,false);
            }
            g.drawCenteredString(font,"Offline preview",cw/2,ch-10,0xffbbbbbb);
        } finally { m.popPose(); }
    }

    @Override public void render(com.mojang.blaze3d.vertex.PoseStack stack,int mx,int my,float delta) {
        LegacyGraphics g = new LegacyGraphics(stack);
        g.fill(0,0,width,height,0xf0181818);
        g.drawCenteredString(font,title,width/2,8,0xffffffff);
        zoom=Math.min(panelW/(float)Math.max(1,width),panelH/(float)Math.max(1,height));
        viewX=panelX+(panelW-width*zoom)/2; viewY=panelY+(panelH-height*zoom)/2;
        g.fill((int)viewX,(int)viewY,(int)(viewX+width*zoom),(int)(viewY+height*zoom),0xff39454b);
        try { valid=TabSettings.parse(draft); } catch(IllegalArgumentException ignored) {}
        g.enableTabScissor((int)viewX,(int)viewY,(int)(viewX+width*zoom),(int)(viewY+height*zoom));
        com.mojang.blaze3d.vertex.PoseStack m=g.pose(); m.pushPose();
        boolean live=false;
        try {
            m.translate(viewX,viewY,0f); m.scale(zoom,zoom,1f);
            Minecraft mc=Minecraft.getInstance();
            if (!previewFailed && mc.level!=null && mc.getConnection()!=null) {
                try {
                    TabPreviewAccess access=(TabPreviewAccess)(Object)mc.gui.getTabList();
                    if(preview==null) preview=access.tabbuso$createPreview();
                    if(access.tabbuso$preparePreview(preview,g,valid)) {
                        preview.drawPreview(g);
                        bx=viewX+preview.previewX()*zoom; by=viewY+preview.previewY()*zoom;
                        bw=preview.previewWidth()*zoom; bh=preview.previewHeight()*zoom; live=true;
                    }
                } catch(RuntimeException|LinkageError e) {
                    previewFailed=true;
                    org.apache.logging.log4j.LogManager.getLogger("Tabbuso").warn("Live preview unavailable; using sample",e);
                }
            }
            if(!live) sample(g,valid);
        } finally { m.popPose(); g.disableTabScissor(); }
        g.drawCenteredString(font,live?"Live preview - drag the tab":"Sample preview - drag the tab",panelX+panelW/2, panelY+panelH+3,0xffbbbbbb);
        if(!error.isEmpty()) g.drawCenteredString(font,font.plainSubstrByWidth(error,width-12),width/2,height-35,0xffff7777);
        for(Label label:labels) g.drawString(font,label.text(),label.x(),label.y(),0xffdddddd,false);
        super.render(stack,mx,my,delta);
    }
}

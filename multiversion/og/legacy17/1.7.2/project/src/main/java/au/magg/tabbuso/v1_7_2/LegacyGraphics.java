package au.magg.tabbuso.v1_7_2;

import au.magg.tabbuso.core.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class LegacyGraphics extends GuiComponent {
    public static final class Pose {
        public void pushPose() { LegacyGLState.pushMatrix(); }
        public void popPose() { LegacyGLState.popMatrix(); }
        public void translate(double x,double y,double z) { LegacyGLState.translatef((float)x,(float)y,(float)z); }
        public void scale(float x,float y,float z) { LegacyGLState.scalef(x,y,z); }
    }
    private final Pose stack = new Pose();
    public LegacyGraphics() {}
    public Pose pose() { return stack; }
    public int guiWidth() { return LegacyWindow.get(Minecraft.getInstance()).getGuiScaledWidth(); }
    public int guiHeight() { return LegacyWindow.get(Minecraft.getInstance()).getGuiScaledHeight(); }
    public void flush() {}
    public void paint(int a,int b,int c,int d,int color) { GuiComponent.method_21878(a,b,c,d,color); }
    public void drawString(Font f,String t,int x,int y,int color,boolean shadow) { if(shadow) f.method_956(t,x,y,color); else f.draw(t,x,y,color); }
    public void center(Font f,String t,int x,int y,int color) { drawString(f,t,x-f.width(t)/2,y,color,true); }
    public void center(Font f,Component t,int x,int y,int color) { drawString(f,t.getColoredString(),x-f.width(t.getColoredString())/2,y,color,true); }
    private boolean savedScissor;
    private final int[] savedScissorBox = new int[4];
    public void enableTabScissor(int l,int t,int r,int b) { LegacyWindow w=LegacyWindow.get(Minecraft.getInstance()); double s=w.getGuiScale(); savedScissor=org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST); LegacyGLReads.ints(org.lwjgl.opengl.GL11.GL_SCISSOR_BOX,savedScissorBox); org.lwjgl.opengl.GL11.glScissor((int)(l*s),(int)(w.getHeight()-b*s),Math.max(0,(int)((r-l)*s)),Math.max(0,(int)((b-t)*s))); org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST); }
    public void disableTabScissor() { org.lwjgl.opengl.GL11.glScissor(savedScissorBox[0],savedScissorBox[1],savedScissorBox[2],savedScissorBox[3]); if (!savedScissor) org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST); }
    private static final ResourceLocation PING = new ResourceLocation("textures/gui/icons.png");
    public void ping(int width,int x,int y,int latency) {
        int icon=latency<0?5:latency<150?0:latency<300?1:latency<600?2:latency<1000?3:4;
        Minecraft.getInstance().getTextureManager().bind(PING);
        LegacyGLState.enableTexture();
        LegacyGLState.color4f(1f,1f,1f,1f);
        int left=x+width-12;
        float bottom=(184+icon*8)/256f, top=(176+icon*8)/256f;
        org.lwjgl.opengl.GL11.glBegin(org.lwjgl.opengl.GL11.GL_QUADS);
        org.lwjgl.opengl.GL11.glTexCoord2f(0,top); org.lwjgl.opengl.GL11.glVertex2f(left,y);
        org.lwjgl.opengl.GL11.glTexCoord2f(0,bottom); org.lwjgl.opengl.GL11.glVertex2f(left,y+8);
        org.lwjgl.opengl.GL11.glTexCoord2f(10/256f,bottom); org.lwjgl.opengl.GL11.glVertex2f(left+10,y+8);
        org.lwjgl.opengl.GL11.glTexCoord2f(10/256f,top); org.lwjgl.opengl.GL11.glVertex2f(left+10,y);
        org.lwjgl.opengl.GL11.glEnd();
    }
}

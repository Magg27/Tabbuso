package au.magg.tabbuso.v1_13_2;

import au.magg.tabbuso.core.*;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class LegacyGraphics extends GuiComponent {
    public static final class Pose {
        public void pushPose() { GlStateManager.pushMatrix(); }
        public void popPose() { GlStateManager.popMatrix(); }
        public void translate(double x,double y,double z) { GlStateManager.translatef((float)x,(float)y,(float)z); }
        public void scale(float x,float y,float z) { GlStateManager.scalef(x,y,z); }
    }
    private final Pose stack = new Pose();
    public LegacyGraphics() {}
    public Pose pose() { return stack; }
    public int guiWidth() { return LegacyWindow.get(Minecraft.getInstance()).getGuiScaledWidth(); }
    public int guiHeight() { return LegacyWindow.get(Minecraft.getInstance()).getGuiScaledHeight(); }
    public void flush() {}
    public void paint(int a,int b,int c,int d,int color) { GuiComponent.fill(a,b,c,d,color); }
    public void drawString(Font f,String t,int x,int y,int color,boolean shadow) { if(shadow) f.drawShadow(t,x,y,color); else f.draw(t,x,y,color); }
    public void center(Font f,String t,int x,int y,int color) { drawString(f,t,x-f.width(t)/2,y,color,true); }
    public void center(Font f,Component t,int x,int y,int color) { drawString(f,t.getColoredString(),x-f.width(t.getColoredString())/2,y,color,true); }
    private boolean savedScissor;
    private final int[] savedScissorBox = new int[4];
    public void enableTabScissor(int l,int t,int r,int b) { com.mojang.blaze3d.platform.Window w=LegacyWindow.get(Minecraft.getInstance()); double s=w.getGuiScale(); savedScissor=org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST); org.lwjgl.opengl.GL11.glGetIntegerv(org.lwjgl.opengl.GL11.GL_SCISSOR_BOX,savedScissorBox); org.lwjgl.opengl.GL11.glScissor((int)(l*s),(int)(w.getHeight()-b*s),Math.max(0,(int)((r-l)*s)),Math.max(0,(int)((b-t)*s))); org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST); }
    public void disableTabScissor() { org.lwjgl.opengl.GL11.glScissor(savedScissorBox[0],savedScissorBox[1],savedScissorBox[2],savedScissorBox[3]); if (!savedScissor) org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST); }
    public void face(ResourceLocation skin,int x,int y) {
        Minecraft.getInstance().getTextureManager().bind(skin);
        GlStateManager.enableTexture();
        GlStateManager.color4f(1f,1f,1f,1f);
        GuiComponent.blit(x,y,8f,8f,8,8,64,64);
        GlStateManager.enableBlend();
        GuiComponent.blit(x,y,40f,8f,8,8,64,64);
        GlStateManager.disableBlend();
    }
}

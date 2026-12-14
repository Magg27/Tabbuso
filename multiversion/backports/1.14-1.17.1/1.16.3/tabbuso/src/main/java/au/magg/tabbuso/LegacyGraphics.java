package au.magg.tabbuso.v1_16_3;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

public final class LegacyGraphics extends GuiComponent {
    private final PoseStack stack;
    public LegacyGraphics(PoseStack stack) { this.stack = stack; }
    public PoseStack pose() { return stack; }
    public int guiWidth() { return Minecraft.getInstance().getWindow().getGuiScaledWidth(); }
    public int guiHeight() { return Minecraft.getInstance().getWindow().getGuiScaledHeight(); }
    public void flush() { Minecraft.getInstance().renderBuffers().bufferSource().endBatch(); }
    public void fill(int a,int b,int c,int d,int color) { GuiComponent.fill(stack,a,b,c,d,color); }
    public void drawString(Font f, FormattedCharSequence t,int x,int y,int color,boolean shadow) { if(shadow) f.drawShadow(stack,t,x,y,color); else f.draw(stack,t,x,y,color); }
    public void drawString(Font f,String t,int x,int y,int color,boolean shadow) { if(shadow) f.drawShadow(stack,t,x,y,color); else f.draw(stack,t,x,y,color); }
    public void drawCenteredString(Font f,String t,int x,int y,int color) { drawString(f,t,x-f.width(t)/2,y,color,true); }
    public void drawCenteredString(Font f,Component t,int x,int y,int color) { drawString(f,t.getVisualOrderText(),x-f.width(t)/2,y,color,true); }
    private boolean savedScissor;
    private final int[] savedScissorBox = new int[4];
    public void enableTabScissor(int l,int t,int r,int b) { com.mojang.blaze3d.platform.Window w=Minecraft.getInstance().getWindow(); double s=w.getGuiScale(); savedScissor=org.lwjgl.opengl.GL11.glIsEnabled(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST); org.lwjgl.opengl.GL11.glGetIntegerv(org.lwjgl.opengl.GL11.GL_SCISSOR_BOX,savedScissorBox); org.lwjgl.opengl.GL11.glScissor((int)(l*s),(int)(w.getHeight()-b*s),Math.max(0,(int)((r-l)*s)),Math.max(0,(int)((b-t)*s))); org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST); }
    public void disableTabScissor() { org.lwjgl.opengl.GL11.glScissor(savedScissorBox[0],savedScissorBox[1],savedScissorBox[2],savedScissorBox[3]); if (!savedScissor) org.lwjgl.opengl.GL11.glDisable(org.lwjgl.opengl.GL11.GL_SCISSOR_TEST); }
    public void face(ResourceLocation skin,int x,int y) {
        Minecraft.getInstance().getTextureManager().bind(skin);
        RenderSystem.enableTexture();
        RenderSystem.color4f(1f,1f,1f,1f);
        GuiComponent.blit(stack,x,y,8f,8f,8,8,64,64);
        RenderSystem.enableBlend();
        GuiComponent.blit(stack,x,y,40f,8f,8,8,64,64);
        RenderSystem.disableBlend();
    }
}

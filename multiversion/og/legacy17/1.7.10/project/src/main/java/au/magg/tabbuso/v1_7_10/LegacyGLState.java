package au.magg.tabbuso.v1_7_10;
import org.lwjgl.opengl.GL11;
final class LegacyGLState {
    private LegacyGLState() {}
    static void activeTexture(int a) { org.lwjgl.opengl.GL13.glActiveTexture(a); }
    static void bindTexture(int a) { GL11.glBindTexture(GL11.GL_TEXTURE_2D,a); }
    static void blendFuncSeparate(int a,int b,int c,int d) { org.lwjgl.opengl.GL14.glBlendFuncSeparate(a,b,c,d); }
    static void color4f(float a,float b,float c,float d) { GL11.glColor4f(a,b,c,d); }
    static void colorMask(boolean a,boolean b,boolean c,boolean d) { GL11.glColorMask(a,b,c,d); }
    static void depthMask(boolean a) { GL11.glDepthMask(a); }
    static void loadIdentity() { GL11.glLoadIdentity(); }
    static void matrixMode(int a) { GL11.glMatrixMode(a); }
    static void ortho(double a,double b,double c,double d,double e,double f) { GL11.glOrtho(a,b,c,d,e,f); }
    static void popMatrix() { GL11.glPopMatrix(); }
    static void pushMatrix() { GL11.glPushMatrix(); }
    static void scalef(float a,float b,float c) { GL11.glScalef(a,b,c); }
    static void translatef(float a,float b,float c) { GL11.glTranslatef(a,b,c); }
    static void viewport(int a,int b,int c,int d) { GL11.glViewport(a,b,c,d); }
    static void enableAlphaTest() { GL11.glEnable(GL11.GL_ALPHA_TEST); }
    static void disableAlphaTest() { GL11.glDisable(GL11.GL_ALPHA_TEST); }
    static void enableBlend() { GL11.glEnable(GL11.GL_BLEND); }
    static void disableBlend() { GL11.glDisable(GL11.GL_BLEND); }
    static void enableCull() { GL11.glEnable(GL11.GL_CULL_FACE); }
    static void disableCull() { GL11.glDisable(GL11.GL_CULL_FACE); }
    static void enableDepthTest() { GL11.glEnable(GL11.GL_DEPTH_TEST); }
    static void disableDepthTest() { GL11.glDisable(GL11.GL_DEPTH_TEST); }
    static void enableTexture() { GL11.glEnable(GL11.GL_TEXTURE_2D); }
    static void disableTexture() { GL11.glDisable(GL11.GL_TEXTURE_2D); }
}

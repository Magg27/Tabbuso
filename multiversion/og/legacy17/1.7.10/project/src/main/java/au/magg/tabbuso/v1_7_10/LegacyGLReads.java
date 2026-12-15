package au.magg.tabbuso.v1_7_10;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

final class LegacyGLReads {
    private static final ThreadLocal<IntBuffer> INTS=ThreadLocal.withInitial(()->BufferUtils.createIntBuffer(16));
    private static final ThreadLocal<FloatBuffer> FLOATS=ThreadLocal.withInitial(()->BufferUtils.createFloatBuffer(16));
    private static final ThreadLocal<ByteBuffer> BYTES=ThreadLocal.withInitial(()->BufferUtils.createByteBuffer(16));
    private LegacyGLReads() {}
    static void ints(int name,int[] values){IntBuffer b=INTS.get();b.clear();GL11.glGetInteger(name,b);for(int i=0;i<values.length;i++)values[i]=b.get(i);}
    static void floats(int name,float[] values){FloatBuffer b=FLOATS.get();b.clear();GL11.glGetFloat(name,b);for(int i=0;i<values.length;i++)values[i]=b.get(i);}
    static void booleans(int name,boolean[] values){ByteBuffer b=BYTES.get();b.clear();GL11.glGetBoolean(name,b);for(int i=0;i<values.length;i++)values[i]=b.get(i)!=0;}
}

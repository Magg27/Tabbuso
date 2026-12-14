package au.magg.tabbuso.v1_16_2;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL30;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import au.magg.tabbuso.v1_16_2.LegacyGraphics;
import com.mojang.math.Matrix4f;
import au.magg.tabbuso.mixin.v1_16_2.LegacyMatrixAccessor;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;

public final class TabTextureCache {
    private static final Logger LOGGER = LogManager.getLogger("Tabbuso");
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("tabbuso.textureCache", "true"));
    private static final boolean CROP = Boolean.parseBoolean(System.getProperty("tabbuso.cropCache", "true"));
    private static final boolean CACHE_ANIMATED = Boolean.getBoolean("tabbuso.textureCacheAnimated");
    private static RenderTarget framebuffer;
    private static Object owner;
    private static long generation;
    private static boolean ready, failed, capturing, redirected;
    private static TabCacheBounds bounds;
    private static int width, height, windowWidth, windowHeight, guiWidth, guiHeight;
    private static long hits, misses, builds, buildNanos, maxBuildNanos, allocations, destructions, animatedSkips, transformSkips;
    private static boolean poseRejected, poseAccepted;
    private static float capturedZ;

    private TabTextureCache() {}

    public static RenderTarget captureTarget() {
        if (!capturing) return null;
        redirected = true;
        return framebuffer;
    }

    public static boolean draw(Minecraft client, LegacyGraphics context, Object currentOwner, long currentGeneration,
                               boolean animated, boolean opening, float left, float top, float right, float bottom, float scale, boolean cropEligible, Consumer<LegacyGraphics> draw) {
        if (!ENABLED || failed || capturing) return false;
        if (net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("vulkanmod")) return false;
        if (GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING) != client.getMainRenderTarget().frameBufferId || GL11.glIsEnabled(GL11.GL_SCISSOR_TEST)) return false;
        if (animated && !CACHE_ANIMATED) { animatedSkips++; return false; }
        Matrix4f pose = context.pose().last().pose();
        LegacyMatrixAccessor matrix = (LegacyMatrixAccessor)(Object)pose;
        if (!TabCachePose.depthOnly(matrix.tabbuso$m00(), matrix.tabbuso$m01(), matrix.tabbuso$m02(), matrix.tabbuso$m03(), matrix.tabbuso$m10(), matrix.tabbuso$m11(), matrix.tabbuso$m12(), matrix.tabbuso$m13(), matrix.tabbuso$m20(), matrix.tabbuso$m21(), matrix.tabbuso$m22(), matrix.tabbuso$m23(), matrix.tabbuso$m30(), matrix.tabbuso$m31(), matrix.tabbuso$m32(), matrix.tabbuso$m33())) {
            if (!poseRejected) { poseRejected = true; LOGGER.warn("[Tabbuso texture] unsupported GUI pose {}", pose); }
            transformSkips++; return false;
        }
        float z = matrix.tabbuso$m32();
        if (!poseAccepted && TabProfile.ENABLED) { poseAccepted = true; LOGGER.info("[Tabbuso texture] depth-only GUI pose z={}", z); }
        int w = client.getWindow().getWidth(), h = client.getWindow().getHeight();
        int gw = context.guiWidth(), gh = context.guiHeight(), gs = (int)client.getWindow().getGuiScale();
        if (w <= 0 || h <= 0 || gw <= 0 || gh <= 0 || gs <= 0) return false;
        try {
            boolean same = ready && owner == currentOwner && windowWidth == w && windowHeight == h && guiWidth == gw && guiHeight == gh && capturedZ == z;
            if (same && generation == currentGeneration) {
                present(client, context, bounds);
                hits++;
                return true;
            }
            TabCacheBounds desired = TabCacheBounds.choose(w, h, gw, gh, gs, left, top, right, bottom, scale, CROP && cropEligible);
            if (!desired.fitsTextureLimit(RenderSystem.maxSupportedTextureSize())) return false;
            long start = System.nanoTime();
            ready = false;
            context.flush();
            GlState originalGl = new GlState();
            int matrixMode = GL11.glGetInteger(GL11.GL_MATRIX_MODE);
            boolean projectionPushed = false;
            LegacyGraphics capture = new LegacyGraphics(new com.mojang.blaze3d.vertex.PoseStack());
            capture.pose().translate(0f, 0f, z);
            if (desired.cropped()) capture.pose().translate(-desired.x(), -desired.y(), 0f);
            try {
                ensureFramebuffer(desired);
                if (desired.cropped()) {
                    RenderSystem.matrixMode(GL11.GL_PROJECTION);
                    RenderSystem.pushMatrix();
                    projectionPushed = true;
                    RenderSystem.loadIdentity();
                    RenderSystem.ortho(0, desired.guiWidth(), desired.guiHeight(), 0, 1000, 3000);
                    RenderSystem.matrixMode(matrixMode);
                }
                RenderSystem.colorMask(true, true, true, true);
                RenderSystem.depthMask(true);
                framebuffer.setClearColor(0f, 0f, 0f, 0f);
                framebuffer.clear(Minecraft.ON_OSX);
                framebuffer.bindWrite(true);
                capturing = true;
                try { draw.accept(capture); }
                finally { capture.flush(); }
                if (GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING) != framebuffer.frameBufferId) throw new IllegalStateException("Offscreen framebuffer binding lost");
            } finally {
                capturing = false;
                try { if (projectionPushed) { RenderSystem.matrixMode(GL11.GL_PROJECTION); RenderSystem.popMatrix(); } RenderSystem.matrixMode(matrixMode); }
                finally { originalGl.restore(); }
            }
            owner = currentOwner; generation = currentGeneration; bounds = desired;
            windowWidth = w; windowHeight = h; guiWidth = gw; guiHeight = gh; capturedZ = z; ready = true;
            long duration = System.nanoTime() - start;
            misses++; builds++; buildNanos += duration; maxBuildNanos = Math.max(maxBuildNanos, duration);
            if (TabProfile.ENABLED && (opening || duration > 4_000_000L)) LOGGER.info("[Tabbuso rebuild] opening={} build_us={} width={} height={}", opening, duration / 1000, width, height);
            present(client, context, desired);
            return true;
        } catch (RuntimeException | LinkageError error) {
            capturing = ready = false; failed = true; owner = null;
            LOGGER.warn("[Tabbuso texture] disabled after immediate cache failure; using direct renderer", error);
            return false;
        }
    }

    private static void ensureFramebuffer(TabCacheBounds desired) {
        if (framebuffer == null || width != desired.pixelWidth() || height != desired.pixelHeight()) {
            release();
            framebuffer = new RenderTarget(desired.pixelWidth(), desired.pixelHeight(), true, Minecraft.ON_OSX);
            width = desired.pixelWidth(); height = desired.pixelHeight();
            framebuffer.setFilterMode(GL11.GL_NEAREST);
            allocations++;
            if (TabProfile.ENABLED) LOGGER.info("[Tabbuso lifecycle] framebuffer allocated width={} height={} allocations={} destructions={}", width, height, allocations, destructions);
        }
    }

    private static void present(Minecraft client, LegacyGraphics context, TabCacheBounds region) {
        GlState saved = new GlState();
        int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        float[] color = new float[4];
        GL11.glGetFloatv(GL11.GL_CURRENT_COLOR, color);
        boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        boolean textured = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        try {
            context.flush();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.blendFuncSeparate(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA, GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
            RenderSystem.disableCull();
            RenderSystem.disableAlphaTest();
            RenderSystem.enableTexture();
            RenderSystem.color4f(1f, 1f, 1f, 1f);
            RenderSystem.bindTexture(framebuffer.getColorTextureId());
            float l = region.x(), t = region.y(), r = l + region.guiWidth(), b = t + region.guiHeight();
            float z = ((LegacyMatrixAccessor)(Object)context.pose().last().pose()).tabbuso$m32();
            com.mojang.blaze3d.vertex.BufferBuilder builder = Tesselator.getInstance().getBuilder();
            builder.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
            builder.vertex(l,t,z).uv(0,1).color(255,255,255,255).endVertex();
            builder.vertex(l,b,z).uv(0,0).color(255,255,255,255).endVertex();
            builder.vertex(r,b,z).uv(1,0).color(255,255,255,255).endVertex();
            builder.vertex(r,t,z).uv(1,1).color(255,255,255,255).endVertex();
            Tesselator.getInstance().end();
        } finally {
            RenderSystem.bindTexture(texture);
            RenderSystem.color4f(color[0],color[1],color[2],color[3]);
            if (alpha) RenderSystem.enableAlphaTest(); else RenderSystem.disableAlphaTest();
            if (textured) RenderSystem.enableTexture(); else RenderSystem.disableTexture();
            saved.restore();
        }
    }

    private static final class GlState {
        private final int draw = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING);
        private final int read = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING);
        private final int[] viewport = new int[4];
        private final boolean depth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        private final boolean depthMask = GL11.glGetBoolean(GL11.GL_DEPTH_WRITEMASK);
        private final boolean blend = GL11.glIsEnabled(GL11.GL_BLEND);
        private final int activeTexture = GL11.glGetInteger(org.lwjgl.opengl.GL13.GL_ACTIVE_TEXTURE);
        private final int boundTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        private final boolean alpha = GL11.glIsEnabled(GL11.GL_ALPHA_TEST);
        private final boolean textured = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        private final float[] currentColor = new float[4];
        private final boolean cull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        private final int srcRgb = GL11.glGetInteger(GL14.GL_BLEND_SRC_RGB);
        private final int dstRgb = GL11.glGetInteger(GL14.GL_BLEND_DST_RGB);
        private final int srcAlpha = GL11.glGetInteger(GL14.GL_BLEND_SRC_ALPHA);
        private final int dstAlpha = GL11.glGetInteger(GL14.GL_BLEND_DST_ALPHA);
        private final boolean[] colorMask = new boolean[4];
        GlState() {
            GL11.glGetIntegerv(GL11.GL_VIEWPORT,viewport);
            GL11.glGetFloatv(GL11.GL_CURRENT_COLOR,currentColor);
            try (org.lwjgl.system.MemoryStack stack = org.lwjgl.system.MemoryStack.stackPush()) {
                java.nio.ByteBuffer mask = stack.malloc(4);
                GL11.glGetBooleanv(GL11.GL_COLOR_WRITEMASK,mask);
                for(int i=0;i<4;i++) colorMask[i]=mask.get(i)!=0;
            }
        }
        void restore() {
            GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER,draw);
            GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER,read);
            RenderSystem.viewport(viewport[0],viewport[1],viewport[2],viewport[3]);
            RenderSystem.depthMask(depthMask);
            RenderSystem.colorMask(colorMask[0],colorMask[1],colorMask[2],colorMask[3]);
            if(depth) RenderSystem.enableDepthTest(); else RenderSystem.disableDepthTest();
            RenderSystem.blendFuncSeparate(srcRgb,dstRgb,srcAlpha,dstAlpha);
            if(blend) RenderSystem.enableBlend(); else RenderSystem.disableBlend();
            if(cull) RenderSystem.enableCull(); else RenderSystem.disableCull();
            RenderSystem.activeTexture(activeTexture);
            RenderSystem.bindTexture(boundTexture);
            RenderSystem.color4f(currentColor[0],currentColor[1],currentColor[2],currentColor[3]);
            if(alpha) RenderSystem.enableAlphaTest(); else RenderSystem.disableAlphaTest();
            if(textured) RenderSystem.enableTexture(); else RenderSystem.disableTexture();
        }
    }

    public static void invalidate(Object currentOwner) {
        if (owner == currentOwner) { owner = null; ready = false; }
    }

    private static void release() {
        if (framebuffer == null) return;
        framebuffer.destroyBuffers(); framebuffer = null; destructions++;
        if (TabProfile.ENABLED) LOGGER.info("[Tabbuso lifecycle] framebuffer destroyed allocations={} destructions={}", allocations, destructions);
    }

    public static void close() {
        ready = capturing = false; owner = null; release();
        if (TabProfile.ENABLED) LOGGER.info("[Tabbuso lifecycle] main renderer closed allocations={} destructions={}", allocations, destructions);
    }

    public static void report() {
        if (!ENABLED || !TabProfile.ENABLED) return;
        long total = hits + misses;
        LOGGER.info("[Tabbuso texture] enabled={} ready={} hits={} misses={} hit_percent={} builds={} build_avg_us={} build_max_us={} attachment_bytes={} animated_skips={} transform_skips={}", !failed, ready, hits, misses, total == 0 ? 0 : hits * 100 / total, builds, builds == 0 ? 0 : buildNanos / builds / 1000, maxBuildNanos / 1000, framebuffer == null ? 0 : (long)width * height * 8, animatedSkips, transformSkips);
        if (bounds != null && framebuffer != null) LOGGER.info("[Tabbuso crop] cropped={} x={} y={} width={} height={} attachment_bytes={} full_window_bytes={}", bounds.cropped(), bounds.x(), bounds.y(), width, height, bounds.attachmentBytes(), (long)windowWidth * windowHeight * 8);
        hits = misses = builds = buildNanos = maxBuildNanos = animatedSkips = transformSkips = 0;
    }
}

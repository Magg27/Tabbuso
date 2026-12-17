package au.magg.tabbuso;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.OptionalInt;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import au.magg.tabbuso.mixin.TabGuiPipelineAccessor;

public final class TabTextureCache {
    private static final Logger LOGGER = LoggerFactory.getLogger("Tabbuso");
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("tabbuso.textureCache", "true"));
    private static final boolean CROP = Boolean.parseBoolean(System.getProperty("tabbuso.cropCache", "true"));
    private static final boolean CACHE_ANIMATED = Boolean.getBoolean("tabbuso.textureCacheAnimated");
    private static TextureTarget framebuffer;
    private static Object owner;
    private static long generation;
    private static boolean ready, failed, capturing, redirected;
    private static TabCacheBounds bounds;
    private static int width, height, windowWidth, windowHeight, guiWidth, guiHeight;
    private static long hits, misses, builds, buildNanos, maxBuildNanos, allocations, destructions, animatedSkips, transformSkips;
    private static RenderPipeline pipeline;
    private static boolean poseRejected, poseAccepted;
    private static float capturedZ;

    private TabTextureCache() {}

    public static RenderTarget captureTarget() {
        if (!capturing) return null;
        redirected = true;
        return framebuffer;
    }

    public static boolean draw(Minecraft client, GuiGraphics context, Object currentOwner, long currentGeneration,
                               boolean animated, boolean opening, float left, float top, float right, float bottom, float scale, boolean cropEligible, Consumer<GuiGraphics> draw) {
        if (!ENABLED || failed || capturing) return false;
        if (animated && !CACHE_ANIMATED) { animatedSkips++; return false; }
        Matrix4f pose = context.pose().last().pose();
        if (!TabCachePose.depthOnly(pose.m00(), pose.m01(), pose.m02(), pose.m03(), pose.m10(), pose.m11(), pose.m12(), pose.m13(), pose.m20(), pose.m21(), pose.m22(), pose.m23(), pose.m30(), pose.m31(), pose.m32(), pose.m33())) {
            if (!poseRejected) { poseRejected = true; LOGGER.warn("[Tabbuso texture] unsupported GUI pose {}", pose); }
            transformSkips++; return false;
        }
        float z = pose.m32();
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
            var desired = TabCacheBounds.choose(w, h, gw, gh, gs, left, top, right, bottom, scale, CROP && cropEligible);
            if (!desired.fitsTextureLimit(RenderSystem.getDevice().getMaxTextureSize())) return false;
            long start = System.nanoTime();
            ready = false;
            context.flush();
            ensureFramebuffer(desired);
            var originalProjection = new Matrix4f(RenderSystem.getProjectionMatrix());
            var originalType = RenderSystem.getProjectionType();
            var capture = new GuiGraphics(client, client.renderBuffers().bufferSource());
            capture.pose().translate(0f, 0f, z);
            if (desired.cropped()) capture.pose().translate(-desired.x(), -desired.y(), 0f);
            try {
                if (desired.cropped()) {
                    var projection = new Matrix4f(originalProjection);
                    projection.m00(2f / desired.guiWidth());
                    projection.m11(-2f / desired.guiHeight());
                    RenderSystem.setProjectionMatrix(projection, originalType);
                }
                RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(framebuffer.getColorTexture(), 0, framebuffer.getDepthTexture(), 1.0);
                redirected = false;
                capturing = true;
                try { draw.accept(capture); }
                finally { capture.flush(); }
                if (!redirected) throw new IllegalStateException("Offscreen framebuffer was not selected");
            } finally {
                capturing = false;
                RenderSystem.setProjectionMatrix(originalProjection, originalType);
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
            framebuffer = new TextureTarget("Tabbuso texture cache", desired.pixelWidth(), desired.pixelHeight(), true);
            width = desired.pixelWidth(); height = desired.pixelHeight();
            framebuffer.setFilterMode(FilterMode.NEAREST);
            framebuffer.getColorTexture().setAddressMode(com.mojang.blaze3d.textures.AddressMode.CLAMP_TO_EDGE);
            allocations++;
            if (TabProfile.ENABLED) LOGGER.info("[Tabbuso lifecycle] framebuffer allocated width={} height={} allocations={} destructions={}", width, height, allocations, destructions);
        }
    }

    private static void present(Minecraft client, GuiGraphics context, TabCacheBounds region) {
        context.flush();
        if (pipeline == null) pipeline = RenderPipeline.builder(TabGuiPipelineAccessor.tabbuso$snippet())
            .withLocation(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("tabbuso", "pipeline/immediate_cache"))
            .withBlend(new BlendFunction(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA))
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withCull(false).build();
        float l = region.x(), t = region.y(), r = l + region.guiWidth(), b = t + region.guiHeight();
        float z = context.pose().last().pose().m32();
        var builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        builder.addVertex(l,t,z).setUv(0,1).setColor(0xffffffff);
        builder.addVertex(l,b,z).setUv(0,0).setColor(0xffffffff);
        builder.addVertex(r,b,z).setUv(1,0).setColor(0xffffffff);
        builder.addVertex(r,t,z).setUv(1,1).setColor(0xffffffff);
        try (var mesh = builder.buildOrThrow()) {
            var vertices = DefaultVertexFormat.POSITION_TEX_COLOR.uploadImmediateVertexBuffer(mesh.vertexBuffer());
            var sequential = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
            var indices = sequential.getBuffer(6);
            try (var pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(client.getMainRenderTarget().getColorTexture(), OptionalInt.empty())) {
                pass.setPipeline(pipeline);
                pass.setVertexBuffer(0, vertices);
                pass.setIndexBuffer(indices, sequential.type());
                pass.bindSampler("Sampler0", framebuffer.getColorTexture());
                pass.drawIndexed(0,6);
            }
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

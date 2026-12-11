package au.magg.tabbuso;

import au.magg.tabbuso.mixin.TabTextureDrawAccessor;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.command.RenderDispatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TabTextureCache {
    private static final Logger LOGGER = LoggerFactory.getLogger("Tabbuso");
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("tabbuso.textureCache", "true"));
    private static final boolean CACHE_ANIMATED = Boolean.getBoolean("tabbuso.textureCacheAnimated");
    private static final long MAX_PIXELS = 3840L * 2160L;
    private static GuiRenderState state;
    private static GuiRenderer renderer, mainRenderer;
    private static Framebuffer framebuffer;
    private static Object owner, pendingOwner;
    private static long generation, pendingGeneration;
    private static int width, height, pendingWidth, pendingHeight, guiWidth, guiHeight, pendingGuiWidth, pendingGuiHeight;
    private static boolean pending, ready, failed, redirected;
    private static long hits, misses, builds, buildNanos, maxBuildNanos, animatedSkips, transformSkips;

    private TabTextureCache() {}

    public static boolean draw(MinecraftClient client, DrawContext context, Object currentOwner, long currentGeneration,
                               boolean animated, Consumer<DrawContext> draw) {
        if (!ENABLED || failed) return false;
        if (animated && !CACHE_ANIMATED) {
            animatedSkips++;
            return false;
        }
        var m = context.getMatrices();
        if (m.m00() != 1f || m.m11() != 1f || m.m01() != 0f || m.m10() != 0f || m.m20() != 0f || m.m21() != 0f) {
            transformSkips++;
            return false;
        }
        int w = client.getWindow().getFramebufferWidth();
        int h = client.getWindow().getFramebufferHeight();
        int gw = context.getScaledWindowWidth();
        int gh = context.getScaledWindowHeight();
        if (w <= 0 || h <= 0 || gw <= 0 || gh <= 0 || (long) w * h > MAX_PIXELS) return false;
        try {
            if (ready && owner == currentOwner && generation == currentGeneration && width == w && height == h && guiWidth == gw && guiHeight == gh) {
                ((TabTextureDrawAccessor) (Object) context).tabbuso$drawTexture(
                    RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA, framebuffer.getColorAttachmentView(),
                    RenderSystem.getSamplerCache().get(FilterMode.NEAREST), 0, 0, gw, gh, 0f, 1f, 1f, 0f, 0xffffffff);
                hits++;
                return true;
            }
            if (!pending) {
                if (state == null) state = new GuiRenderState();
                state.clear();
                var capture = new DrawContext(client, state, 0, 0);
                draw.accept(capture);
                pendingOwner = currentOwner;
                pendingGeneration = currentGeneration;
                pendingWidth = w;
                pendingHeight = h;
                pendingGuiWidth = gw;
                pendingGuiHeight = gh;
                pending = true;
                misses++;
            }
        } catch (RuntimeException | LinkageError error) {
            fail(error);
        }
        return false;
    }

    public static void renderPending(GuiRenderer main, GpuBufferSlice fog, VertexConsumerProvider.Immediate consumers,
                                     OrderedRenderCommandQueue queue, RenderDispatcher dispatcher) {
        if (!pending || failed || main == renderer) return;
        long start = System.nanoTime();
        boolean saved = false;
        try {
            mainRenderer = main;
            ready = false;
            if (framebuffer == null || width != pendingWidth || height != pendingHeight) {
                if (framebuffer != null) framebuffer.delete();
                framebuffer = null;
                framebuffer = new SimpleFramebuffer("Tabbuso texture cache", pendingWidth, pendingHeight, true);
            }
            width = pendingWidth;
            height = pendingHeight;
            if (renderer == null) renderer = new GuiRenderer(state, consumers, queue, dispatcher, List.of());
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(framebuffer.getColorAttachment(), 0, framebuffer.getDepthAttachment(), 1.0);
            RenderSystem.backupProjectionMatrix();
            saved = true;
            redirected = false;
            renderer.render(fog);
            renderer.incrementFrame();
            if (!redirected) throw new IllegalStateException("Offscreen framebuffer was not selected");
            owner = pendingOwner;
            generation = pendingGeneration;
            guiWidth = pendingGuiWidth;
            guiHeight = pendingGuiHeight;
            ready = true;
            long duration = System.nanoTime() - start;
            builds++;
            buildNanos += duration;
            maxBuildNanos = Math.max(maxBuildNanos, duration);
        } catch (RuntimeException | LinkageError error) {
            fail(error);
        } finally {
            if (saved) RenderSystem.restoreProjectionMatrix();
            pending = false;
            pendingOwner = null;
            if (state != null) state.clear();
        }
    }

    public static void invalidate(Object currentOwner) {
        if (owner == currentOwner) {
            owner = null;
            ready = false;
        }
        if (pendingOwner == currentOwner) {
            pending = false;
            pendingOwner = null;
            if (state != null) state.clear();
        }
    }

    public static Framebuffer target(GuiRenderer caller, MinecraftClient client) {
        if (caller == renderer && framebuffer != null) {
            redirected = true;
            return framebuffer;
        }
        return client.getFramebuffer();
    }

    private static void fail(Throwable error) {
        failed = true;
        pending = ready = false;
        owner = pendingOwner = null;
        LOGGER.warn("[Tabbuso texture] disabled after offscreen cache failure; using direct renderer", error);
    }

    public static void close(GuiRenderer caller) {
        if (caller != mainRenderer) return;
        mainRenderer = null;
        pending = ready = false;
        owner = pendingOwner = null;
        if (renderer != null) {
            var previous = renderer;
            renderer = null;
            previous.close();
        }
        if (framebuffer != null) {
            framebuffer.delete();
            framebuffer = null;
        }
        state = null;
    }

    public static void report() {
        if (!ENABLED) return;
        long total = hits + misses;
        LOGGER.info("[Tabbuso texture] enabled={} ready={} hits={} misses={} hit_percent={} builds={} build_avg_us={} build_max_us={} attachment_bytes={} animated_skips={} transform_skips={}",
            !failed, ready, hits, misses, total == 0 ? 0 : hits * 100 / total, builds,
            builds == 0 ? 0 : buildNanos / builds / 1000, maxBuildNanos / 1000,
            framebuffer == null ? 0 : (long) width * height * 8, animatedSkips, transformSkips);
        hits = misses = builds = buildNanos = maxBuildNanos = animatedSkips = transformSkips = 0;
    }
}

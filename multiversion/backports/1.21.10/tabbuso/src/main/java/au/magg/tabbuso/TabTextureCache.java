package au.magg.tabbuso;

import au.magg.tabbuso.mixin.TabTextureDrawAccessor;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class TabTextureCache {
    private static final Logger LOGGER = LoggerFactory.getLogger("Tabbuso");
    private static final boolean ENABLED = Boolean.parseBoolean(System.getProperty("tabbuso.textureCache", "true"));
    private static final boolean FLIP_Y = Boolean.parseBoolean(System.getProperty("tabbuso.textureFlipY", Boolean.toString(!FabricLoader.getInstance().isModLoaded("vulkanmod"))));
    private static final float TOP_V = FLIP_Y ? 1f : 0f;
    private static final float BOTTOM_V = FLIP_Y ? 0f : 1f;
    private static final boolean CROP = Boolean.parseBoolean(System.getProperty("tabbuso.cropCache", "true"));
    private static final boolean CACHE_ANIMATED = Boolean.getBoolean("tabbuso.textureCacheAnimated");
    private static final boolean SINGLE_PASS = Boolean.parseBoolean(System.getProperty("tabbuso.singlePass", "true"));
    private static final boolean OPEN_SINGLE_PASS = Boolean.parseBoolean(System.getProperty("tabbuso.openSinglePass", "true"));
    private static final boolean COLD_SINGLE_PASS = Boolean.getBoolean("tabbuso.coldSinglePass");
    private static boolean pendingOpening;
    private static long refreshReuses, openingReuses, coldReuses;
    private static long sizeSkips;
    private static GuiRenderState state;
    private static GuiRenderer renderer, mainRenderer;
    private static RenderTarget framebuffer;
    private static Object owner, pendingOwner;
    private static long generation, pendingGeneration;
    private static int width, height, pendingWidth, pendingHeight, guiWidth, guiHeight, pendingGuiWidth, pendingGuiHeight;
    private static boolean pending, ready, failed, redirected;
    private static TabCacheBounds bounds, pendingBounds;
    private static int windowWidth, windowHeight, pendingWindowWidth, pendingWindowHeight, pendingScale;
    private static long allocations, destructions;
    private static long hits, misses, builds, buildNanos, maxBuildNanos, animatedSkips, transformSkips;

    private TabTextureCache() {}

    public static boolean draw(Minecraft client, GuiGraphics context, Object currentOwner, long currentGeneration,
                               boolean animated, boolean opening, float left, float top, float right, float bottom, float scale, boolean cropEligible, Consumer<GuiGraphics> draw) {
        if (!ENABLED || failed) return false;
        if (animated && !CACHE_ANIMATED) {
            if (TabProfile.ENABLED) animatedSkips++;
            return false;
        }
        var m = context.pose();
        if (m.m00() != 1f || m.m11() != 1f || m.m01() != 0f || m.m10() != 0f || m.m20() != 0f || m.m21() != 0f) {
            if (TabProfile.ENABLED) transformSkips++;
            return false;
        }
        int w = client.getWindow().getWidth();
        int h = client.getWindow().getHeight();
        int gw = context.guiWidth();
        int gh = context.guiHeight();
        if (w <= 0 || h <= 0 || gw <= 0 || gh <= 0) return false;
        try {
            boolean sameWindow = ready && owner == currentOwner && windowWidth == w && windowHeight == h && guiWidth == gw && guiHeight == gh;
            if (sameWindow && generation == currentGeneration) {
                present(context, bounds);
                if (TabProfile.ENABLED) hits++;
                return true;
            }
            int guiScale = client.getWindow().getGuiScale();
            var desired = TabCacheBounds.choose(w, h, gw, gh, guiScale, left, top, right, bottom, scale, CROP && cropEligible);
            int maxTextureSize = RenderSystem.getDevice().getMaxTextureSize();
            if (!desired.fitsTextureLimit(maxTextureSize)) {
                if (TabProfile.ENABLED && sizeSkips++ == 0) LOGGER.info("[Tabbuso cache limit] rejected window={}x{} target={}x{} device_max={} max_pixels={}", w, h, desired.pixelWidth(), desired.pixelHeight(), maxTextureSize, TabCacheBounds.MAX_CACHE_PIXELS);
                return false;
            }
            boolean compatible = sameWindow && desired.equals(bounds);
            if (!pending) {
                if (state == null) state = new GuiRenderState();
                state.reset();
                var capture = new GuiGraphics(client, state);
                if (desired.cropped()) capture.pose().translate(-desired.x(), -desired.y());
                draw.accept(capture);
                pendingOpening = opening;
                pendingOwner = currentOwner;
                pendingGeneration = currentGeneration;
                pendingBounds = desired;
                pendingScale = guiScale;
                pendingWindowWidth = w;
                pendingWindowHeight = h;
                pendingWidth = desired.pixelWidth();
                pendingHeight = desired.pixelHeight();
                pendingGuiWidth = gw;
                pendingGuiHeight = gh;
                pending = true;
                if (TabProfile.ENABLED) misses++;
            }
            if (SINGLE_PASS && pending && pendingOwner == currentOwner && pendingGeneration == currentGeneration && desired.equals(pendingBounds) && pendingWindowWidth == w && pendingWindowHeight == h && pendingGuiWidth == gw && pendingGuiHeight == gh) {
                boolean existing = framebuffer != null && width == pendingWidth && height == pendingHeight;
                if (compatible || (OPEN_SINGLE_PASS && existing)) {
                    present(context, desired);
                    if (TabProfile.ENABLED) {
                        refreshReuses++;
                        if (!compatible) openingReuses++;
                    }
                    return true;
                }
                if (COLD_SINGLE_PASS) {
                    ensureFramebuffer();
                    present(context, desired);
                    if (TabProfile.ENABLED) coldReuses++;
                    return true;
                }
            }
        } catch (RuntimeException | LinkageError error) {
            fail(error);
        }
        return false;
    }

    private static void present(GuiGraphics context, TabCacheBounds region) {
        ((TabTextureDrawAccessor) (Object) context).tabbuso$drawTexture(
            RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA, framebuffer.getColorTextureView(),
            region.x(), region.y(), region.x() + region.guiWidth(), region.y() + region.guiHeight(), 0f, 1f, TOP_V, BOTTOM_V, 0xffffffff);
    }

    public static float projectionWidth(GuiRenderer caller, float original) {
        return caller == renderer && pending && pendingBounds.cropped() ? (float)pendingWidth / pendingScale : original;
    }

    public static float projectionHeight(GuiRenderer caller, float original) {
        return caller == renderer && pending && pendingBounds.cropped() ? (float)pendingHeight / pendingScale : original;
    }

    public static int scissorHeight(GuiRenderer caller, int original) {
        return caller == renderer && pending && pendingBounds.cropped() ? pendingHeight : original;
    }

    private static void ensureFramebuffer() {
        if (framebuffer == null || width != pendingWidth || height != pendingHeight) {
            ready = false;
            if (framebuffer != null) {
                framebuffer.destroyBuffers();
                destructions++;
                if (TabProfile.ENABLED) LOGGER.info("[Tabbuso lifecycle] framebuffer destroyed allocations={} destructions={}", allocations, destructions);
            }
            framebuffer = null;
            framebuffer = new TextureTarget("Tabbuso texture cache", pendingWidth, pendingHeight, true);
            framebuffer.getColorTexture().setTextureFilter(FilterMode.NEAREST, false);
            framebuffer.getColorTexture().setAddressMode(com.mojang.blaze3d.textures.AddressMode.CLAMP_TO_EDGE);
            allocations++;
            if (TabProfile.ENABLED) LOGGER.info("[Tabbuso lifecycle] framebuffer allocated width={} height={} allocations={} destructions={}", pendingWidth, pendingHeight, allocations, destructions);
        }
        width = pendingWidth;
        height = pendingHeight;
    }

    public static void renderPending(GuiRenderer main, GpuBufferSlice fog, MultiBufferSource.BufferSource consumers,
                                     SubmitNodeCollector queue, FeatureRenderDispatcher dispatcher) {
        if (!pending || failed || main == renderer) return;
        long start = TabProfile.ENABLED ? System.nanoTime() : 0L;
        boolean saved = false;
        try {
            mainRenderer = main;
            ready = false;
            ensureFramebuffer();
            if (renderer == null) renderer = new GuiRenderer(state, consumers, queue, dispatcher, List.of());
            RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(framebuffer.getColorTexture(), 0, framebuffer.getDepthTexture(), 1.0);
            RenderSystem.backupProjectionMatrix();
            saved = true;
            redirected = false;
            renderer.render(fog);
            renderer.incrementFrameNumber();
            if (!redirected) throw new IllegalStateException("Offscreen framebuffer was not selected");
            owner = pendingOwner;
            generation = pendingGeneration;
            bounds = pendingBounds;
            windowWidth = pendingWindowWidth;
            windowHeight = pendingWindowHeight;
            guiWidth = pendingGuiWidth;
            guiHeight = pendingGuiHeight;
            ready = true;
            if (TabProfile.ENABLED) {
                long duration = System.nanoTime() - start;
                builds++;
                buildNanos += duration;
                maxBuildNanos = Math.max(maxBuildNanos, duration);
                if (pendingOpening || duration > 4_000_000L) LOGGER.info("[Tabbuso rebuild] opening={} build_us={} width={} height={}", pendingOpening, duration / 1000, width, height);
            }
        } catch (RuntimeException | LinkageError error) {
            fail(error);
        } finally {
            if (saved) RenderSystem.restoreProjectionMatrix();
            pending = false;
            pendingOwner = null;
            pendingBounds = null;
            if (state != null) state.reset();
        }
    }

    public static void invalidate(Object currentOwner) {
        if (TabProfile.ENABLED && (owner == currentOwner || pendingOwner == currentOwner)) LOGGER.info("[Tabbuso lifecycle] invalidate ready={} pending={} framebuffer_retained={}", ready, pending, framebuffer != null);
        if (owner == currentOwner) {
            owner = null;
            ready = false;
        }
        if (pendingOwner == currentOwner) {
            pending = false;
            pendingOwner = null;
            pendingBounds = null;
            if (state != null) state.reset();
        }
    }

    public static RenderTarget target(GuiRenderer caller, Minecraft client) {
        if (caller == renderer && framebuffer != null) {
            redirected = true;
            return framebuffer;
        }
        return client.getMainRenderTarget();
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
            framebuffer.destroyBuffers();
            framebuffer = null;
            destructions++;
            if (TabProfile.ENABLED) LOGGER.info("[Tabbuso lifecycle] framebuffer destroyed allocations={} destructions={}", allocations, destructions);
        }
        state = null;
        if (TabProfile.ENABLED) LOGGER.info("[Tabbuso lifecycle] main renderer closed allocations={} destructions={}", allocations, destructions);
    }

    public static void report() {
        if (!ENABLED || !TabProfile.ENABLED) return;
        long total = hits + misses;
        LOGGER.info("[Tabbuso texture] enabled={} ready={} hits={} misses={} hit_percent={} builds={} build_avg_us={} build_max_us={} attachment_bytes={} animated_skips={} transform_skips={}",
            !failed, ready, hits, misses, total == 0 ? 0 : hits * 100 / total, builds,
            builds == 0 ? 0 : buildNanos / builds / 1000, maxBuildNanos / 1000,
            framebuffer == null ? 0 : (long) width * height * 8, animatedSkips, transformSkips);
        if (bounds != null && framebuffer != null) LOGGER.info("[Tabbuso crop] cropped={} x={} y={} width={} height={} attachment_bytes={} full_window_bytes={}", bounds.cropped(), bounds.x(), bounds.y(), width, height, bounds.attachmentBytes(), (long)windowWidth * windowHeight * 8);
        LOGGER.info("[Tabbuso singlepass] enabled={} reused_on_refresh={} texture_presentations={}", SINGLE_PASS, refreshReuses, hits + refreshReuses);
        LOGGER.info("[Tabbuso opening cache] existing_buffer_reuses={} cold_buffer_reuses={} cold_enabled={}", openingReuses, coldReuses, COLD_SINGLE_PASS);
        if (sizeSkips != 0) LOGGER.info("[Tabbuso cache limit] size_skips={}", sizeSkips);
        sizeSkips = 0;
        refreshReuses = openingReuses = coldReuses = 0;
        hits = misses = builds = buildNanos = maxBuildNanos = animatedSkips = transformSkips = 0;
    }
}

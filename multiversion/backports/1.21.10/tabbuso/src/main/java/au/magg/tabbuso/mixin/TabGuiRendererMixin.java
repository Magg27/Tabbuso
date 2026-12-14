package au.magg.tabbuso.mixin;

import au.magg.tabbuso.TabTextureCache;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.CachedOrthoProjectionMatrixBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class TabGuiRendererMixin {
    @Shadow @Final private MultiBufferSource.BufferSource bufferSource;
    @Shadow @Final private SubmitNodeCollector submitNodeCollector;
    @Shadow @Final private FeatureRenderDispatcher featureRenderDispatcher;

    @Inject(method = "render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V", at = @At("HEAD"))
    private void tabbuso$renderTexture(GpuBufferSlice fogBuffer, CallbackInfo ci) {
        TabTextureCache.renderPending((GuiRenderer) (Object) this, fogBuffer, bufferSource, submitNodeCollector, featureRenderDispatcher);
    }

    @Redirect(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getMainRenderTarget()Lcom/mojang/blaze3d/pipeline/RenderTarget;"), require = 1)
    private RenderTarget tabbuso$selectFramebuffer(Minecraft client) {
        return TabTextureCache.target((GuiRenderer) (Object) this, client);
    }

    @Redirect(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/CachedOrthoProjectionMatrixBuffer;getBuffer(FF)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"), require = 1)
    private GpuBufferSlice tabbuso$projection(CachedOrthoProjectionMatrixBuffer buffer, float width, float height) {
        var caller = (GuiRenderer) (Object) this;
        return buffer.getBuffer(TabTextureCache.projectionWidth(caller, width), TabTextureCache.projectionHeight(caller, height));
    }

    @Redirect(method = "enableScissor", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getHeight()I"), require = 1)
    private int tabbuso$scissorHeight(Window window) {
        return TabTextureCache.scissorHeight((GuiRenderer) (Object) this, window.getHeight());
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void tabbuso$closeTexture(CallbackInfo ci) {
        TabTextureCache.close((GuiRenderer) (Object) this);
    }
}

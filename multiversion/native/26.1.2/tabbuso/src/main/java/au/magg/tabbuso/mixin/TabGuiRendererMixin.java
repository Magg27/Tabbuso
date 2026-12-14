package au.magg.tabbuso.mixin;

import au.magg.tabbuso.TabTextureCache;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.renderer.state.WindowRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.Projection;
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

    @Redirect(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/Projection;setupOrtho(FFFFZ)V"), require = 1)
    private void tabbuso$projection(Projection projection, float near, float far, float width, float height, boolean invertY) {
        var caller = (GuiRenderer) (Object) this;
        projection.setupOrtho(near, far, TabTextureCache.projectionWidth(caller, width), TabTextureCache.projectionHeight(caller, height), invertY);
    }

    @Redirect(method = "enableScissor", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/state/WindowRenderState;height:I"), require = 1)
    private int tabbuso$scissorHeight(WindowRenderState window) {
        return TabTextureCache.scissorHeight((GuiRenderer) (Object) this, window.height);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void tabbuso$closeTexture(CallbackInfo ci) {
        TabTextureCache.close((GuiRenderer) (Object) this);
    }
}

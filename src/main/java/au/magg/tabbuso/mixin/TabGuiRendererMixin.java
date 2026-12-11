package au.magg.tabbuso.mixin;

import au.magg.tabbuso.TabTextureCache;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.command.RenderDispatcher;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public abstract class TabGuiRendererMixin {
    @Shadow @Final private VertexConsumerProvider.Immediate vertexConsumers;
    @Shadow @Final private OrderedRenderCommandQueue commandQueue;
    @Shadow @Final private RenderDispatcher dispatcher;

    @Inject(method = "render(Lcom/mojang/blaze3d/buffers/GpuBufferSlice;)V", at = @At("HEAD"))
    private void tabbuso$renderTexture(GpuBufferSlice fogBuffer, CallbackInfo ci) {
        TabTextureCache.renderPending((GuiRenderer) (Object) this, fogBuffer, vertexConsumers, commandQueue, dispatcher);
    }

    @Redirect(method = "renderPreparedDraws", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MinecraftClient;getFramebuffer()Lnet/minecraft/client/gl/Framebuffer;"), require = 1)
    private Framebuffer tabbuso$selectFramebuffer(MinecraftClient client) {
        return TabTextureCache.target((GuiRenderer) (Object) this, client);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void tabbuso$closeTexture(CallbackInfo ci) {
        TabTextureCache.close((GuiRenderer) (Object) this);
    }
}

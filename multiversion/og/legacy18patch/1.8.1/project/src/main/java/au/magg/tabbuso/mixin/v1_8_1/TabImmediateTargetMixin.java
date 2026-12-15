package au.magg.tabbuso.mixin.v1_8_1;

import au.magg.tabbuso.v1_8_1.TabTextureCache;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class TabImmediateTargetMixin {
    @Inject(method = "getMainRenderTarget", at = @At("HEAD"), cancellable = true)
    private void tabbuso$redirect(CallbackInfoReturnable<RenderTarget> cir) {
        RenderTarget target = TabTextureCache.captureTarget();
        if (target != null) cir.setReturnValue(target);
    }

    @Inject(method = "reloadResources()V", at = @At("HEAD"))
    private void tabbuso$reload(CallbackInfo ci) { au.magg.tabbuso.v1_8_1.CachedTabText.invalidateFonts(); }

    @Inject(method = "connect(Lnet/minecraft/client/world/ClientWorld;Ljava/lang/String;)V", at = @At("HEAD"))
    private void tabbuso$worldTransition(CallbackInfo ci) {
        Minecraft client = (Minecraft)(Object)this;
        if (client.gui != null && client.gui.getTabList() != null) {
            ((au.magg.tabbuso.v1_8_1.TabPreviewAccess)(Object)client.gui.getTabList()).tabbuso$clearRenderer();
        }
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void tabbuso$close(CallbackInfo ci) {
        TabTextureCache.close();
    }
}

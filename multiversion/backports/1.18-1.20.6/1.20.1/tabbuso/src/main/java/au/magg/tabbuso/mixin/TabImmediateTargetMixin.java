package au.magg.tabbuso.mixin.v1_20_1;

import au.magg.tabbuso.v1_20_1.TabTextureCache;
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
        var target = TabTextureCache.captureTarget();
        if (target != null) cir.setReturnValue(target);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void tabbuso$close(CallbackInfo ci) {
        TabTextureCache.close();
    }
}

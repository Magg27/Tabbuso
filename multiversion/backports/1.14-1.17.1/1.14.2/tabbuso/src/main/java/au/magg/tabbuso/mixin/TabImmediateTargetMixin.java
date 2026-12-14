package au.magg.tabbuso.mixin.v1_14_2;

import au.magg.tabbuso.v1_14_2.TabTextureCache;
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

    @Inject(method = "reloadResourcePacks()Ljava/util/concurrent/CompletableFuture;", at = @At("HEAD"))
    private void tabbuso$reload(CallbackInfoReturnable<java.util.concurrent.CompletableFuture<Void>> cir) { au.magg.tabbuso.v1_14_2.CachedTabText.invalidateFonts(); }

    @Inject(method = "tick", at = @At("RETURN"))
    private void tabbuso$configTick(CallbackInfo ci) { au.magg.tabbuso.v1_14_2.TabClientCommands.tick((Minecraft)(Object)this); }

    @Inject(method = "close", at = @At("HEAD"))
    private void tabbuso$close(CallbackInfo ci) {
        TabTextureCache.close();
    }
}

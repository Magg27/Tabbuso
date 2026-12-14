package au.magg.tabbench.mixin;

import au.magg.tabbench.Benchmark;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerTabOverlay.class)
public abstract class GuiMixin {
    @Inject(method="extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",at=@At("HEAD"),order=800)
    private void tabbench$begin(GuiGraphicsExtractor graphics, CallbackInfo ci) { au.magg.tabbench.AutoWorld.beforeHud(Minecraft.getInstance()); Benchmark.begin(Minecraft.getInstance()); }
    @Inject(method="extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",at=@At("RETURN"),order=1200)
    private void tabbench$end(GuiGraphicsExtractor graphics, CallbackInfo ci) { try { Benchmark.finish(Minecraft.getInstance()); } finally { au.magg.tabbench.AutoWorld.afterHud(Minecraft.getInstance()); } }
}

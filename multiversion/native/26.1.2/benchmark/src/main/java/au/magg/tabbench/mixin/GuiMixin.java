package au.magg.tabbench.mixin;

import au.magg.tabbench.Benchmark;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Inject(method="extractTabList",at=@At("HEAD"),order=800)
    private void tabbench$begin(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) { au.magg.tabbench.AutoWorld.beforeHud(Minecraft.getInstance()); Benchmark.begin(Minecraft.getInstance()); }
    @Inject(method="extractTabList",at=@At("RETURN"),order=1200)
    private void tabbench$end(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo ci) { try { Benchmark.finish(Minecraft.getInstance()); } finally { au.magg.tabbench.AutoWorld.afterHud(Minecraft.getInstance()); } }
}

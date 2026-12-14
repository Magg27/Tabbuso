package au.magg.tabbuso.mixin.v1_20_6;

import au.magg.tabbuso.v1_20_6.CachedTabText;
import net.minecraft.client.gui.font.FontManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FontManager.class)
public abstract class TabFontManagerMixin {
    @Inject(method = {"apply(Lnet/minecraft/client/gui/font/FontManager$Preparation;Lnet/minecraft/util/profiling/ProfilerFiller;)V", "updateOptions"}, at = @At("HEAD"))
    private void tabbuso$invalidate(CallbackInfo ci) {
        CachedTabText.invalidateFonts();
    }
}

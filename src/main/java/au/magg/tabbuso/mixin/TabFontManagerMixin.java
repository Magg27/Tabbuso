package au.magg.tabbuso.mixin;

import au.magg.tabbuso.CachedTabText;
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

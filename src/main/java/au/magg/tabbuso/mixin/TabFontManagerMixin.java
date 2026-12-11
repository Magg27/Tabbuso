package au.magg.tabbuso.mixin;

import au.magg.tabbuso.CachedTabText;
import net.minecraft.client.font.FontManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FontManager.class)
public abstract class TabFontManagerMixin {
    @Inject(method = {"reload(Lnet/minecraft/client/font/FontManager$ProviderIndex;Lnet/minecraft/util/profiler/Profiler;)V", "setActiveFilters"}, at = @At("HEAD"))
    private void tabbuso$invalidate(CallbackInfo ci) {
        CachedTabText.invalidateFonts();
    }
}

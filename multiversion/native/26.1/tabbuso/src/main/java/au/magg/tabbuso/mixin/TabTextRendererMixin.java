package au.magg.tabbuso.mixin;

import au.magg.tabbuso.CachedTabText;
import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Font.class)
public abstract class TabTextRendererMixin {
    @Inject(method = "prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;", at = @At("HEAD"), cancellable = true)
    private void tabbuso$lookup(FormattedCharSequence text, float x, float y, int color, boolean shadow, boolean trackEmpty, int background, CallbackInfoReturnable<Font.PreparedText> cir) {
        if (text instanceof CachedTabText cached) {
            var value = cached.get((Font)(Object)this, x, y, color, shadow, trackEmpty, background);
            if (value != null) cir.setReturnValue(value);
        }
    }

    @Inject(method = "prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;", at = @At("RETURN"))
    private void tabbuso$store(FormattedCharSequence text, float x, float y, int color, boolean shadow, boolean trackEmpty, int background, CallbackInfoReturnable<Font.PreparedText> cir) {
        if (text instanceof CachedTabText cached) {
            cached.put((Font)(Object)this, x, y, color, shadow, trackEmpty, background, cir.getReturnValue());
        }
    }
}

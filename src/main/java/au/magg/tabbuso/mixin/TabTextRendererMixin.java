package au.magg.tabbuso.mixin;

import au.magg.tabbuso.CachedTabText;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.OrderedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TextRenderer.class)
public abstract class TabTextRendererMixin {
    @Inject(method = "prepare(Lnet/minecraft/text/OrderedText;FFIZZI)Lnet/minecraft/client/font/TextRenderer$GlyphDrawable;", at = @At("HEAD"), cancellable = true)
    private void tabbuso$lookup(OrderedText text, float x, float y, int color, boolean shadow, boolean trackEmpty, int background, CallbackInfoReturnable<TextRenderer.GlyphDrawable> cir) {
        if (text instanceof CachedTabText cached) {
            var value = cached.get((TextRenderer)(Object)this, x, y, color, shadow, trackEmpty, background);
            if (value != null) cir.setReturnValue(value);
        }
    }

    @Inject(method = "prepare(Lnet/minecraft/text/OrderedText;FFIZZI)Lnet/minecraft/client/font/TextRenderer$GlyphDrawable;", at = @At("RETURN"))
    private void tabbuso$store(OrderedText text, float x, float y, int color, boolean shadow, boolean trackEmpty, int background, CallbackInfoReturnable<TextRenderer.GlyphDrawable> cir) {
        if (text instanceof CachedTabText cached) {
            cached.put((TextRenderer)(Object)this, x, y, color, shadow, trackEmpty, background, cir.getReturnValue());
        }
    }
}

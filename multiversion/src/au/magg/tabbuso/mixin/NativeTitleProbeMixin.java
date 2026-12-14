package au.magg.tabbuso.mixin;
import org.apache.logging.log4j.LogManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets = "net.minecraft.client.gui.screens.TitleScreen", remap = false)
public abstract class NativeTitleProbeMixin {
    @Inject(method = "init()V", at = @At("RETURN"), require = 1, remap = false)
    private void tabbuso$smokeMenu(CallbackInfo ci) {
        LogManager.getLogger("Tabbuso").info("[Tabbuso smoke] TITLE_INIT");
    }
}

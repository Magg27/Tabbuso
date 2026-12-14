package au.magg.tabbuso.mixin.v1_15_2;
import org.apache.logging.log4j.LogManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets = "net.minecraft.class_442", remap = false)
public abstract class IntermediaryTitleProbeMixin {
    @Unique private boolean tabbuso$menuReported;
    @Inject(method = "render(IIF)V", at = @At("RETURN"), require = 1, remap = false)
    private void tabbuso$smokeMenu(CallbackInfo ci) {
        if (!tabbuso$menuReported) {
            tabbuso$menuReported = true;
            LogManager.getLogger("Tabbuso").info("[Tabbuso smoke] TITLE_INIT legacy-render");
        }
    }
}

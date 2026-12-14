package au.magg.tabbuso.mixin;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(TitleScreen.class) public abstract class NativeTitleProbeMixin { @Inject(method="init()V",at=@At("RETURN")) private void tabbuso$probe(CallbackInfo ci) { org.slf4j.LoggerFactory.getLogger("Tabbuso").info("[Tabbuso smoke] TITLE_INIT"); } }

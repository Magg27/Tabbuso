package au.magg.tabbuso.mixin.v1_19;
import au.magg.tabbuso.v1_19.TabClientCommands;
import au.magg.tabbuso.v1_19.TabCommandConfig;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(LocalPlayer.class)
public abstract class LegacyCommandMixin {
    @Inject(method="command(Ljava/lang/String;)V",at=@At("HEAD"),cancellable=true)
    private void tabbuso$command(String command, CallbackInfo ci) {
        if (!TabCommandConfig.matches(command)) return;
        ci.cancel();
        TabClientCommands.execute(command);
    }
}

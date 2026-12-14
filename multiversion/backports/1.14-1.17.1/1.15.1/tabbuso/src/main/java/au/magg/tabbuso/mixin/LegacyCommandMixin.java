package au.magg.tabbuso.mixin.v1_15_1;
import au.magg.tabbuso.v1_15_1.TabClientCommands;
import au.magg.tabbuso.v1_15_1.TabCommandConfig;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(LocalPlayer.class)
public abstract class LegacyCommandMixin {
    @Inject(method="chat(Ljava/lang/String;)V",at=@At("HEAD"),cancellable=true)
    private void tabbuso$command(String command, CallbackInfo ci) {
        if (!command.startsWith("/")) return;
        command=command.substring(1);
        if (!TabCommandConfig.matches(command)) return;
        ci.cancel();
        TabClientCommands.execute(command);
    }
}

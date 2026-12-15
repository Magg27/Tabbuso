package au.magg.tabbuso.mixin.v1_11_2;

import au.magg.tabbuso.core.TabCommandConfig;
import au.magg.tabbuso.v1_11_2.TabClientCommands;
import net.minecraft.entity.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public abstract class LegacyCommandMixin {
    @Inject(method="chat(Ljava/lang/String;)V",at=@At("HEAD"),cancellable=true)
    private void tabbuso$command(String command,CallbackInfo ci){if(!command.startsWith("/"))return;String input=command.substring(1);if(!TabCommandConfig.matches(input))return;ci.cancel();TabClientCommands.execute(input);}
}

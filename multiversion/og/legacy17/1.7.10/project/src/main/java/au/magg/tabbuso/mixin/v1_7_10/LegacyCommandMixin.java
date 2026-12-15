package au.magg.tabbuso.mixin.v1_7_10;

import au.magg.tabbuso.core.TabCommandConfig;
import au.magg.tabbuso.v1_7_10.TabClientCommands;
import net.minecraft.entity.player.ControllablePlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ControllablePlayerEntity.class)
public abstract class LegacyCommandMixin {
    @Inject(method="method_1262(Ljava/lang/String;)V",at=@At("HEAD"),cancellable=true)
    private void tabbuso$command(String command,CallbackInfo ci){if(!command.startsWith("/"))return;String input=command.substring(1);if(!TabCommandConfig.matches(input))return;ci.cancel();TabClientCommands.execute(input);}
}

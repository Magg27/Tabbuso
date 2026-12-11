package au.magg.tabbuso.mixin;

import au.magg.tabbuso.TabClientCommands;
import au.magg.tabbuso.TabCommandConfig;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.CommandTreeS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientPlayNetworkHandler.class, priority = 1500)
public abstract class TabClientCommandMixin {
    @Inject(method = "onCommandTree", at = @At("RETURN"))
    private void tabbuso$registerCommands(CommandTreeS2CPacket packet, CallbackInfo ci) {
        TabClientCommands.register(((ClientPlayNetworkHandler)(Object)this).getCommandDispatcher());
    }

    @Inject(method = "sendChatCommand", at = @At("HEAD"), cancellable = true)
    private void tabbuso$localCommand(String command, CallbackInfo ci) {
        if (!TabCommandConfig.matches(command)) return;
        ci.cancel();
        TabClientCommands.execute(command);
    }
}

package au.magg.tabbuso.mixin.v1_16_2;

import au.magg.tabbuso.v1_16_2.TabClientCommands;
import au.magg.tabbuso.v1_16_2.TabCommandConfig;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundCommandsPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientPacketListener.class, priority = 1500)
public abstract class TabClientCommandMixin {
    @Inject(method = "handleCommands", at = @At("RETURN"))
    private void tabbuso$registerCommands(ClientboundCommandsPacket packet, CallbackInfo ci) {
        TabClientCommands.register(((ClientPacketListener)(Object)this).getCommands());
    }

}

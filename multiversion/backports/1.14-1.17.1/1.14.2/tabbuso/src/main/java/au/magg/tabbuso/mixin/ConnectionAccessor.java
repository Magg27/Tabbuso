package au.magg.tabbuso.mixin.v1_14_2;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ClientPacketListener.class)
public interface ConnectionAccessor {
    @Accessor("connection")
    Connection tabbuso$getConnection();
}

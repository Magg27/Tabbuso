package au.magg.tabbench.mixin;

import java.util.function.Supplier;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.GameType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(PlayerInfo.class)
public interface PlayerInfoAccessor {
    @Accessor("skinLookup") void tabbench$skin(Supplier<PlayerSkin> value);
    @Accessor("gameMode") void tabbench$mode(GameType value);
    @Accessor("latency") void tabbench$latency(int value);
}

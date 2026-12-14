package au.magg.tabbench.mixin;

import au.magg.tabbench.Benchmark;
import java.util.List;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerTabOverlay.class)
public abstract class CollectorMixin {
    @Inject(method="getPlayerInfos",at=@At("RETURN"),order=1200,require=0)
    private void tabbench$count(CallbackInfoReturnable<List<PlayerInfo>> cir) { Benchmark.collected(cir.getReturnValue().size()); }
}

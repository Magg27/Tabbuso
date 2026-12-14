package au.magg.tabbench.mixin;

import au.magg.tabbench.Benchmark;
import java.util.Collection;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPacketListener.class)
public abstract class NetworkMixin {
    @Inject(method={"getListedOnlinePlayers","getOnlinePlayers"},at=@At("RETURN"),cancellable=true)
    private void tabbench$roster(CallbackInfoReturnable<Collection<PlayerInfo>> cir) {
        var result=Benchmark.roster((ClientPacketListener)(Object)this,cir.getReturnValue());
        if (result != cir.getReturnValue()) cir.setReturnValue(result);
    }
}

package au.magg.tabbench.mixin;

import au.magg.tabbench.AutoWorld;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class AutoWorldMixin {
    @Inject(method="tick",at=@At("RETURN"))
    private void tabbench$autoWorld(CallbackInfo ci) {
        AutoWorld.tick((Minecraft)(Object)this);
    }
}

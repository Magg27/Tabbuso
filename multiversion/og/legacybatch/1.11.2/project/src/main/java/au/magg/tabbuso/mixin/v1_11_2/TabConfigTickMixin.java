package au.magg.tabbuso.mixin.v1_11_2;

import au.magg.tabbuso.v1_11_2.TabClientCommands;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class TabConfigTickMixin {
    @Inject(method="tick",at=@At("RETURN"))
    private void tabbuso$configTick(CallbackInfo ci){TabClientCommands.tick((Minecraft)(Object)this);}
}

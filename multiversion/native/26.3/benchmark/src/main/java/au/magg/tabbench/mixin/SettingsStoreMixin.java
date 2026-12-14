package au.magg.tabbench.mixin;

import au.magg.tabbench.Regression;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets="au.magg.tabbuso.TabSettings$Store",remap=false)
public abstract class SettingsStoreMixin {
    @Inject(method="current",at=@At("RETURN"),cancellable=true,remap=false,require=0)
    private void tabbench$settings(long now, CallbackInfoReturnable<Object> cir) {
        if(!Regression.ENABLED) return;
        Object actual=cir.getReturnValue();
        Object tested=Regression.settings(actual);
        if(tested!=actual) cir.setReturnValue(tested);
    }
}

package au.magg.tabbuso.mixin.v1_20_3;

import au.magg.tabbuso.v1_20_3.TabClientCommands;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public abstract class TabChatMenuMixin {
    @Inject(method = "handleComponentClicked(Lnet/minecraft/network/chat/Style;)Z", at = @At("HEAD"), cancellable = true)
    private void tabbuso$menuClick(Style style, CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof ChatScreen && style != null && TabClientCommands.handleMenuClick(style.getClickEvent())) {
            cir.setReturnValue(true);
        }
    }
}

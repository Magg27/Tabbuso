package au.magg.tabbuso.mixin;

import au.magg.tabbuso.TabClientCommands;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public abstract class TabChatMenuMixin {
    @Inject(method = "handleComponentClicked", at = @At("HEAD"), cancellable = true)
    private void tabbuso$menuClick(Style style, boolean insert, CallbackInfoReturnable<Boolean> cir) {
        if (style != null && TabClientCommands.handleMenuClick(style.getClickEvent())) {
            cir.setReturnValue(true);
        }
    }
}

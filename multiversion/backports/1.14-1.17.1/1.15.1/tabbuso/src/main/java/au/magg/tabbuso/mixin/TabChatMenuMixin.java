package au.magg.tabbuso.mixin.v1_15_1;

import au.magg.tabbuso.v1_15_1.TabClientCommands;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public abstract class TabChatMenuMixin {
    @Inject(method = "handleComponentClicked(Lnet/minecraft/network/chat/Component;)Z", at = @At("HEAD"), cancellable = true)
    private void tabbuso$menuClick(Component component, CallbackInfoReturnable<Boolean> cir) {
        if ((Object)this instanceof ChatScreen && component != null && TabClientCommands.handleMenuClick(component.getStyle().getClickEvent())) {
            cir.setReturnValue(true);
        }
    }
}

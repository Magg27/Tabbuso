package au.magg.tabbuso.mixin.v1_13_2;

import au.magg.tabbuso.v1_13_2.TabClientCommands;
import net.minecraft.client.gui.screen.ChatScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Screen.class)
public abstract class TabChatMenuMixin {
    @Inject(method="handleTextClick",at=@At("HEAD"),cancellable=true)
    private void tabbuso$menuClick(Component component,CallbackInfoReturnable<Boolean> cir){if((Object)this instanceof ChatScreen&&component!=null&&TabClientCommands.handleMenuClick(component.getStyle().getClickEvent()))cir.setReturnValue(true);}
}

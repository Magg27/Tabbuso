package au.magg.tabbuso.v1_8_1;

import au.magg.tabbuso.core.TabCommandConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;

public final class TabClientCommands {
    private static boolean pendingConfig;
    private static final ClickEvent MENU_CLICK=new ClickEvent(net.minecraft.text.ClickEventAction.RUN_COMMAND,"/tabbuso config");
    private TabClientCommands() {}
    public static void tick(Minecraft mc){
        if(mc.getConnection()==null){pendingConfig=false;return;}
        if(pendingConfig){pendingConfig=false;if(mc.player!=null)mc.setScreen(new TabConfigScreen(null));}
    }
    private static Component text(String value,ChatFormatting color){Component part=new TextComponent(value);part.getStyle().setFormatting(color);return part;}
    public static boolean handleMenuClick(ClickEvent event){if(!MENU_CLICK.equals(event))return false;pendingConfig=true;return true;}
    public static int execute(String command){
        Minecraft mc=Minecraft.getInstance();
        try{
            if(TabCommandConfig.action(command)==TabCommandConfig.Action.CONFIG){pendingConfig=true;return 1;}
            String version=FabricLoader.getInstance().getModContainer("tabbuso").orElseThrow(IllegalStateException::new).getMetadata().getVersion().getFriendlyString();
            Component title=text("Tabbuso\n",ChatFormatting.DARK_RED);title.getStyle().setBold(true);
            Component menu=text("Menu",ChatFormatting.DARK_RED);menu.getStyle().setUnderline(true).setClickEvent(MENU_CLICK).setHoverEvent(new HoverEvent(net.minecraft.text.HoverEventAction.SHOW_TEXT,new TextComponent("Open Tabbuso settings")));
            Component message=new TextComponent("").append(title).append(text("A high-performance player list renderer.\nA mod by ",ChatFormatting.GRAY)).append(text("12BarBruise",ChatFormatting.WHITE)).append(text(".\nVersion: ",ChatFormatting.GRAY)).append(text(version+"\n",ChatFormatting.WHITE)).append(menu);
            mc.gui.getChatHud().addMessage(message);return 1;
        }catch(Exception e){Component prefix=text("[",ChatFormatting.DARK_GRAY);Component name=text("Tabbuso",ChatFormatting.DARK_RED);name.getStyle().setBold(true);mc.gui.getChatHud().addMessage(prefix.append(name).append(text("] ",ChatFormatting.DARK_GRAY)).append(text(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage(),ChatFormatting.RED)));return 0;}
    }
}

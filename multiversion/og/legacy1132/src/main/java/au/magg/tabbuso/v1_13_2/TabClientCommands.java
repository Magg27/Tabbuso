package au.magg.tabbuso.v1_13_2;

import au.magg.tabbuso.core.TabCommandConfig;
import au.magg.tabbuso.core.TabCommandRegistration;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;

public final class TabClientCommands {
    private static boolean pendingConfig;
    private static CommandDispatcher<?> registered;
    private static final ClickEvent MENU_CLICK=new ClickEvent(ClickEvent.Action.RUN_COMMAND,"/tabbuso config");
    private TabClientCommands() {}
    private static <S> void register(CommandDispatcher<S> dispatcher){TabCommandRegistration.register(dispatcher,name->LiteralArgumentBuilder.<S>literal(name).executes(c->execute(c.getInput())));}
    public static void tick(Minecraft mc){
        if(mc.getConnection()==null){registered=null;pendingConfig=false;return;}
        CommandDispatcher<?> dispatcher=mc.getConnection().getCommands();
        if(dispatcher!=null&&registered!=dispatcher){register(dispatcher);registered=dispatcher;}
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
            Component menu=text("Menu",ChatFormatting.DARK_RED);menu.getStyle().setUnderline(true).setClickEvent(MENU_CLICK).setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT,new TextComponent("Open Tabbuso settings")));
            Component message=new TextComponent("").append(title).append(text("A high-performance player list renderer.\nA mod by ",ChatFormatting.GRAY)).append(text("12BarBruise",ChatFormatting.WHITE)).append(text(".\nVersion: ",ChatFormatting.GRAY)).append(text(version+"\n",ChatFormatting.WHITE)).append(menu);
            mc.gui.getChatHud().addMessage(message);return 1;
        }catch(Exception e){Component prefix=text("[",ChatFormatting.DARK_GRAY);Component name=text("Tabbuso",ChatFormatting.DARK_RED);name.getStyle().setBold(true);mc.gui.getChatHud().addMessage(prefix.append(name).append(text("] ",ChatFormatting.DARK_GRAY)).append(text(e.getMessage()==null?e.getClass().getSimpleName():e.getMessage(),ChatFormatting.RED)));return 0;}
    }
}

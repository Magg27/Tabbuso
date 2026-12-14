package au.magg.tabbuso.v1_14_1;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;

public final class TabClientCommands {
    private TabClientCommands() {}
    private static volatile boolean pendingConfig;

    public static void tick(Minecraft client) {
        if (!pendingConfig) return;
        pendingConfig = false;
        if (client.player != null) client.setScreen(new TabConfigScreen(null));
    }

    private static LiteralArgumentBuilder<SharedSuggestionProvider> literal(String name) {
        return LiteralArgumentBuilder.<SharedSuggestionProvider>literal(name).executes(c -> execute(c.getInput()));
    }

    public static void register(CommandDispatcher<SharedSuggestionProvider> dispatcher) {
        if (dispatcher.getRoot().getChild("tabbuso") != null) return;
        LiteralArgumentBuilder<SharedSuggestionProvider> root = literal("tabbuso");
        for (String name : TabCommandConfig.SUBCOMMANDS) root.then(literal(name));
        dispatcher.register(root);
    }

    private static Component message(String line, boolean failed) {
        Component text = new net.minecraft.network.chat.TextComponent("[").withStyle(ChatFormatting.DARK_GRAY)
            .append(new net.minecraft.network.chat.TextComponent("Tabbuso").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD))
            .append(new net.minecraft.network.chat.TextComponent("] ").withStyle(ChatFormatting.DARK_GRAY));
        if (failed) {
            return text.append(new net.minecraft.network.chat.TextComponent(line).withStyle(ChatFormatting.RED));
        }
        String[] fields = line.split(" \\| ");
        for (int i = 0; i < fields.length; i++) {
            if (i != 0) text.append(new net.minecraft.network.chat.TextComponent(" | ").withStyle(ChatFormatting.DARK_GRAY));
            String field = fields[i];
            int split = field.indexOf(" = ");
            int delimiter = 3;
            if (split < 0) {
                split = field.indexOf(": ");
                delimiter = 2;
            }
            if (split > 0) {
                text.append(new net.minecraft.network.chat.TextComponent(field.substring(0, split)).withStyle(ChatFormatting.GRAY));
                text.append(new net.minecraft.network.chat.TextComponent(field.substring(split, split + delimiter)).withStyle(ChatFormatting.DARK_GRAY));
                text.append(new net.minecraft.network.chat.TextComponent(field.substring(split + delimiter)).withStyle(ChatFormatting.WHITE));
            } else {
                text.append(new net.minecraft.network.chat.TextComponent(field).withStyle(ChatFormatting.WHITE));
            }
        }
        return text;
    }

    private static final ClickEvent MENU_CLICK = new ClickEvent(ClickEvent.Action.RUN_COMMAND,"/tabbuso config");

    public static boolean handleMenuClick(ClickEvent event) {
        if (!MENU_CLICK.equals(event)) return false;
        openConfig();
        return true;
    }

    public static void openConfig() {
        Minecraft client = Minecraft.getInstance();
        pendingConfig = true;
    }

    private static Component menuLink() {
        return new net.minecraft.network.chat.TextComponent("Menu").withStyle(style -> style.setColor(ChatFormatting.DARK_RED)
            .setUnderlined(true).setClickEvent(MENU_CLICK)
            .setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new net.minecraft.network.chat.TextComponent("Open Tabbuso settings"))));
    }

    public static int execute(String command) {
        Minecraft client = Minecraft.getInstance();
        if (!client.isSameThread()) {
            client.execute(() -> execute(command));
            return 1;
        }
        try {
            TabCommandConfig.Action action = TabCommandConfig.action(command);
            if (action == TabCommandConfig.Action.ROOT) {
                String version = FabricLoader.getInstance().getModContainer("tabbuso").orElseThrow(IllegalStateException::new).getMetadata().getVersion().getFriendlyString();
                client.gui.getChat().addMessage(new net.minecraft.network.chat.TextComponent("")
                    .append(new net.minecraft.network.chat.TextComponent("Tabbuso\n").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD))
                    .append(new net.minecraft.network.chat.TextComponent("A high-performance player list renderer.\n").withStyle(ChatFormatting.GRAY))
                    .append(new net.minecraft.network.chat.TextComponent("A mod by ").withStyle(ChatFormatting.GRAY))
                    .append(new net.minecraft.network.chat.TextComponent("12BarBruise").withStyle(ChatFormatting.WHITE))
                    .append(new net.minecraft.network.chat.TextComponent(".\nVersion: ").withStyle(ChatFormatting.GRAY))
                    .append(new net.minecraft.network.chat.TextComponent(version + "\n").withStyle(ChatFormatting.WHITE))
                    .append(menuLink()));
                return 1;
            }
            openConfig();
            return 1;
        } catch (Exception error) {
            client.gui.getChat().addMessage(message(error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage(), true));
            return 0;
        }
    }
}

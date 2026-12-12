package au.magg.tabbuso;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;

public final class TabClientCommands {
    private TabClientCommands() {}

    private static LiteralArgumentBuilder<ClientSuggestionProvider> literal(String name) {
        return LiteralArgumentBuilder.<ClientSuggestionProvider>literal(name).executes(c -> execute(c.getInput()));
    }

    public static void register(CommandDispatcher<ClientSuggestionProvider> dispatcher) {
        if (dispatcher.getRoot().getChild("tabbuso") != null) return;
        var root = literal("tabbuso");
        for (String name : TabCommandConfig.SUBCOMMANDS) root.then(literal(name));
        dispatcher.register(root);
    }

    private static Component message(String line, boolean failed) {
        var text = Component.literal("[").withStyle(ChatFormatting.DARK_GRAY)
            .append(Component.literal("Tabbuso").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
            .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
        if (failed) {
            return text.append(Component.literal(line).withStyle(ChatFormatting.RED));
        }
        String[] fields = line.split(" \\| ");
        for (int i = 0; i < fields.length; i++) {
            if (i != 0) text.append(Component.literal(" | ").withStyle(ChatFormatting.DARK_GRAY));
            String field = fields[i];
            int split = field.indexOf(" = ");
            int delimiter = 3;
            if (split < 0) {
                split = field.indexOf(": ");
                delimiter = 2;
            }
            if (split > 0) {
                text.append(Component.literal(field.substring(0, split)).withStyle(ChatFormatting.GRAY));
                text.append(Component.literal(field.substring(split, split + delimiter)).withStyle(ChatFormatting.DARK_GRAY));
                text.append(Component.literal(field.substring(split + delimiter)).withStyle(ChatFormatting.GREEN));
            } else {
                text.append(Component.literal(field).withStyle(ChatFormatting.WHITE));
            }
        }
        return text;
    }

    private static final ClickEvent MENU_CLICK = new ClickEvent.RunCommand("/tabbuso config");

    public static boolean handleMenuClick(ClickEvent event) {
        if (!MENU_CLICK.equals(event)) return false;
        openConfig();
        return true;
    }

    public static void openConfig() {
        var client = Minecraft.getInstance();
        client.schedule(() -> {
            if (client.player != null) client.setScreen(new TabConfigScreen(null));
        });
    }

    private static Component menuLink() {
        return Component.literal("Menu").withStyle(style -> style.withColor(ChatFormatting.AQUA)
            .withUnderlined(true).withClickEvent(MENU_CLICK)
            .withHoverEvent(new HoverEvent.ShowText(Component.literal("Open Tabbuso settings"))));
    }

    public static int execute(String command) {
        var client = Minecraft.getInstance();
        if (!client.isSameThread()) {
            client.execute(() -> execute(command));
            return 1;
        }
        try {
            var action = TabCommandConfig.action(command);
            if (action == TabCommandConfig.Action.ROOT) {
                var version = FabricLoader.getInstance().getModContainer("tabbuso").orElseThrow().getMetadata().getVersion().getFriendlyString();
                var author = net.minecraft.world.item.component.ResolvableProfile.createUnresolved("12BarBruise");
                var head = Component.object(new net.minecraft.network.chat.contents.objects.PlayerSprite(author, true));
                client.gui.getChat().addMessage(Component.empty().append(Component.literal("Tabbuso ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal("v" + version).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" | Author: ").withStyle(ChatFormatting.GRAY))
                    .append(head).append(Component.literal(" 12BarBruise").withStyle(ChatFormatting.GREEN)));
                client.gui.getChat().addMessage(Component.empty().append(menuLink())
                    .append(Component.literal(" — Click to configure Tabbuso").withStyle(ChatFormatting.GRAY)));
                return 1;
            }
            if (action == TabCommandConfig.Action.CONFIG) {
                openConfig();
                return 1;
            }
            if (action == TabCommandConfig.Action.BACKEND) {
                var backend = NativeEngine.backend();
                client.gui.getChat().addMessage(message("Backend: " + backend.name() + " | ABI: " + backend.abiVersion() + " | Java: " + Runtime.version(), false));
                return 1;
            }
            client.gui.getChat().addMessage(message("/tabbuso — Version and author", false));
            client.gui.getChat().addMessage(Component.empty().append(menuLink())
                .append(Component.literal(" — /tabbuso config").withStyle(ChatFormatting.GRAY)));
            client.gui.getChat().addMessage(message("/tabbuso backend — Native backend details", false));
            client.gui.getChat().addMessage(message("/tabbuso help — Available commands", false));
            return 1;
        } catch (Exception error) {
            client.gui.getChat().addMessage(message(error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage(), true));
            return 0;
        }
    }
}

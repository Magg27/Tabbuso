package au.magg.tabbuso;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.network.chat.Component;

public final class TabClientCommands {
    private TabClientCommands() {}

    private static LiteralArgumentBuilder<ClientSuggestionProvider> literal(String name) {
        return LiteralArgumentBuilder.<ClientSuggestionProvider>literal(name).executes(c -> execute(c.getInput()));
    }

    public static void register(CommandDispatcher<ClientSuggestionProvider> dispatcher) {
        if (dispatcher.getRoot().getChild("tabbuso") != null) return;
        var root = literal("tabbuso");
        for (String name : new String[]{"help", "config", "reset", "backend"}) root.then(literal(name));
        for (String name : new String[]{"scale", "maxplayers", "rows", "columns", "adaptive", "header", "footer"}) {
            root.then(literal(name).then(RequiredArgumentBuilder.<ClientSuggestionProvider, String>argument("value", StringArgumentType.greedyString()).executes(c -> execute(c.getInput()))));
        }
        root.then(literal("mode").then(literal("rows")).then(literal("columns")).then(literal("adaptive")));
        root.then(literal("autofit").then(literal("true")).then(literal("false")));
        root.then(literal("horizontal").then(literal("left")).then(literal("center")).then(literal("right")));
        root.then(literal("vertical").then(literal("top")).then(literal("center")).then(literal("bottom")));
        root.then(literal("clear").then(literal("header")).then(literal("footer")));
        dispatcher.register(root);
    }

    private static Component message(String line, boolean failed) {
        var text = Component.literal("[").withStyle(ChatFormatting.DARK_GRAY)
            .append(Component.literal("Tabbuso").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
            .append(Component.literal("] ").withStyle(ChatFormatting.DARK_GRAY));
        if (failed) {
            return text.append(Component.literal(line).withStyle(ChatFormatting.RED));
        }
        if (line.startsWith("Restored") || line.endsWith("restored to server default")) {
            return text.append(Component.literal(line).withStyle(ChatFormatting.GREEN));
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

    public static int execute(String command) {
        var client = Minecraft.getInstance();
        if (!client.isSameThread()) {
            client.execute(() -> execute(command));
            return 1;
        }
        try {
            if (command.strip().equals("tabbuso")) {
                var version = FabricLoader.getInstance().getModContainer("tabbuso").orElseThrow().getMetadata().getVersion().getFriendlyString();
                var author = net.minecraft.world.item.component.ResolvableProfile.createUnresolved("12BarBruise");
                var head = Component.object(new net.minecraft.network.chat.contents.objects.PlayerSprite(author, true));
                client.gui.getChat().addMessage(Component.empty().append(Component.literal("Tabbuso ").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                    .append(Component.literal("v" + version).withStyle(ChatFormatting.WHITE))
                    .append(Component.literal(" | Author: ").withStyle(ChatFormatting.GRAY))
                    .append(head).append(Component.literal(" 12BarBruise").withStyle(ChatFormatting.GREEN)));
                client.gui.getChat().addMessage(message("Use /tabbuso help for commands", false));
                return 1;
            }
            if (command.strip().equals("tabbuso backend")) {
                var backend = NativeEngine.backend();
                client.gui.getChat().addMessage(message("Backend: " + backend.name() + " | ABI: " + backend.abiVersion() + " | Java: " + Runtime.version(), false));
                return 1;
            }
            var path = FabricLoader.getInstance().getConfigDir().resolve("tabbuso.properties");
            for (String line : TabCommandConfig.run(path, command).split("\\R")) {
                client.gui.getChat().addMessage(message(line, false));
            }
            return 1;
        } catch (Exception error) {
            client.gui.getChat().addMessage(message(error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage(), true));
            return 0;
        }
    }
}

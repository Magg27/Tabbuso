package au.magg.tabbuso;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class TabClientCommands {
    private TabClientCommands() {}

    private static LiteralArgumentBuilder<ClientCommandSource> literal(String name) {
        return LiteralArgumentBuilder.<ClientCommandSource>literal(name).executes(c -> execute(c.getInput()));
    }

    public static void register(CommandDispatcher<ClientCommandSource> dispatcher) {
        if (dispatcher.getRoot().getChild("tabbuso") != null) return;
        var root = literal("tabbuso");
        for (String name : new String[]{"help", "config", "reset", "backend"}) root.then(literal(name));
        for (String name : new String[]{"scale", "maxplayers", "rows", "columns", "adaptive", "header", "footer"}) {
            root.then(literal(name).then(RequiredArgumentBuilder.<ClientCommandSource, String>argument("value", StringArgumentType.greedyString()).executes(c -> execute(c.getInput()))));
        }
        root.then(literal("mode").then(literal("rows")).then(literal("columns")).then(literal("adaptive")));
        root.then(literal("autofit").then(literal("true")).then(literal("false")));
        root.then(literal("clear").then(literal("header")).then(literal("footer")));
        dispatcher.register(root);
    }

    private static Text message(String line, boolean failed) {
        var text = Text.literal("[").formatted(Formatting.DARK_GRAY)
            .append(Text.literal("Tabbuso").formatted(Formatting.AQUA, Formatting.BOLD))
            .append(Text.literal("] ").formatted(Formatting.DARK_GRAY));
        if (failed) {
            return text.append(Text.literal(line).formatted(Formatting.RED));
        }
        if (line.startsWith("Restored") || line.endsWith("restored to server default")) {
            return text.append(Text.literal(line).formatted(Formatting.GREEN));
        }
        String[] fields = line.split(" \\| ");
        for (int i = 0; i < fields.length; i++) {
            if (i != 0) text.append(Text.literal(" | ").formatted(Formatting.DARK_GRAY));
            String field = fields[i];
            int split = field.indexOf(" = ");
            int delimiter = 3;
            if (split < 0) {
                split = field.indexOf(": ");
                delimiter = 2;
            }
            if (split > 0) {
                text.append(Text.literal(field.substring(0, split)).formatted(Formatting.GRAY));
                text.append(Text.literal(field.substring(split, split + delimiter)).formatted(Formatting.DARK_GRAY));
                text.append(Text.literal(field.substring(split + delimiter)).formatted(Formatting.GREEN));
            } else {
                text.append(Text.literal(field).formatted(Formatting.WHITE));
            }
        }
        return text;
    }

    public static int execute(String command) {
        var client = MinecraftClient.getInstance();
        if (!client.isOnThread()) {
            client.execute(() -> execute(command));
            return 1;
        }
        try {
            if (command.strip().equals("tabbuso backend")) {
                var backend = NativeEngine.backend();
                client.inGameHud.getChatHud().addMessage(message("Backend: " + backend.name() + " | ABI: " + backend.abiVersion() + " | Java: " + Runtime.version(), false));
                return 1;
            }
            var path = FabricLoader.getInstance().getConfigDir().resolve("tabbuso.properties");
            for (String line : TabCommandConfig.run(path, command).split("\\R")) {
                client.inGameHud.getChatHud().addMessage(message(line, false));
            }
            return 1;
        } catch (Exception error) {
            client.inGameHud.getChatHud().addMessage(message(error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage(), true));
            return 0;
        }
    }
}

package au.magg.tabbuso;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientCommandSource;
import net.minecraft.text.Text;

public final class TabClientCommands {
    private TabClientCommands() {}

    private static LiteralArgumentBuilder<ClientCommandSource> literal(String name) {
        return LiteralArgumentBuilder.<ClientCommandSource>literal(name).executes(c -> execute(c.getInput()));
    }

    public static void register(CommandDispatcher<ClientCommandSource> dispatcher) {
        if (dispatcher.getRoot().getChild("tabbuso") != null) return;
        var root = literal("tabbuso");
        for (String name : new String[]{"help", "config", "reset"}) root.then(literal(name));
        for (String name : new String[]{"scale", "maxplayers", "rows", "columns", "adaptive", "header", "footer"}) {
            root.then(literal(name).then(RequiredArgumentBuilder.<ClientCommandSource, String>argument("value", StringArgumentType.greedyString()).executes(c -> execute(c.getInput()))));
        }
        root.then(literal("mode").then(literal("rows")).then(literal("columns")).then(literal("adaptive")));
        root.then(literal("autofit").then(literal("true")).then(literal("false")));
        root.then(literal("clear").then(literal("header")).then(literal("footer")));
        dispatcher.register(root);
    }

    public static int execute(String command) {
        var client = MinecraftClient.getInstance();
        if (!client.isOnThread()) {
            client.execute(() -> execute(command));
            return 1;
        }
        try {
            var path = FabricLoader.getInstance().getConfigDir().resolve("tabbuso.properties");
            for (String line : TabCommandConfig.run(path, command).split("\\R")) {
                client.inGameHud.getChatHud().addMessage(Text.literal("[Tabbuso] " + line));
            }
            return 1;
        } catch (Exception error) {
            client.inGameHud.getChatHud().addMessage(Text.literal("[Tabbuso] " + error.getMessage()));
            return 0;
        }
    }
}

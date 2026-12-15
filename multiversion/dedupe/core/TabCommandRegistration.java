package au.magg.tabbuso.core;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.function.Function;

public final class TabCommandRegistration {
    private TabCommandRegistration() {}
    public static <S> void register(CommandDispatcher<S> dispatcher,Function<String,LiteralArgumentBuilder<S>> factory) {
        if(dispatcher.getRoot().getChild("tabbuso")!=null) return;
        LiteralArgumentBuilder<S> root=factory.apply("tabbuso");
        for(String name:TabCommandConfig.SUBCOMMANDS) root.then(factory.apply(name));
        dispatcher.register(root);
    }
}

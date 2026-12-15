import au.magg.tabbuso.core.*;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.concurrent.atomic.AtomicInteger;

public final class CommandTest45 {
    public static void main(String[] args)throws Exception{
        CommandDispatcher<Object> dispatcher=new CommandDispatcher<>();AtomicInteger calls=new AtomicInteger();
        TabCommandRegistration.register(dispatcher,name->{calls.incrementAndGet();return LiteralArgumentBuilder.<Object>literal(name).executes(c->TabCommandConfig.action(c.getInput())==TabCommandConfig.Action.ROOT?17:23);});
        if(calls.get()!=1+TabCommandConfig.SUBCOMMANDS.size()||dispatcher.execute("tabbuso",new Object())!=17||dispatcher.execute("tabbuso config",new Object())!=23)throw new AssertionError("registration");
        TabCommandRegistration.register(dispatcher,name->{throw new AssertionError("duplicate registration");});
        if(dispatcher.getRoot().getChild("tabbuso").getChild("config")==null)throw new AssertionError("config node");
        System.out.println("COMMAND_REGISTRATION=PASS");
    }
}

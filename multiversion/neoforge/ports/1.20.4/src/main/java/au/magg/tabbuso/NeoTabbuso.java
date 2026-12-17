package au.magg.tabbuso;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
@Mod("tabbuso")
public final class NeoTabbuso {
    public NeoTabbuso() { net.neoforged.fml.ModLoadingContext.get().registerExtensionPoint(net.neoforged.neoforge.client.ConfigScreenHandler.ConfigScreenFactory.class, () -> new net.neoforged.neoforge.client.ConfigScreenHandler.ConfigScreenFactory((mc,parent) -> new TabConfigScreen(parent))); net.neoforged.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup); }
    private void setup(FMLClientSetupEvent event) { event.enqueueWork(() -> { new TabbusoClient().onInitializeClient(); org.apache.logging.log4j.LogManager.getLogger("Tabbuso").info("[Tabbuso NeoForge] INITIALIZED minecraft=1.20.4 implementation=renderer-1.20.4"); }); }
}

package au.magg.tabbuso;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
@Mod(value="tabbuso",dist=Dist.CLIENT)
public final class NeoTabbuso {
    public NeoTabbuso(net.neoforged.bus.api.IEventBus bus, net.neoforged.fml.ModContainer container) { container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class, (mc,parent) -> new TabConfigScreen(parent)); bus.addListener(this::setup); }
    private void setup(FMLClientSetupEvent event) { event.enqueueWork(() -> { new TabbusoClient().onInitializeClient(); org.apache.logging.log4j.LogManager.getLogger("Tabbuso").info("[Tabbuso NeoForge] INITIALIZED minecraft=1.21.10 implementation=renderer-1.21.10"); }); }
}

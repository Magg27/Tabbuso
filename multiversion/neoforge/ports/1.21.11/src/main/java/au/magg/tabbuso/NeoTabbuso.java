package au.magg.tabbuso;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.apache.logging.log4j.LogManager;

@Mod(value = "tabbuso", dist = Dist.CLIENT)
public final class NeoTabbuso {
    public NeoTabbuso(IEventBus bus, ModContainer container) {
        container.registerExtensionPoint(net.neoforged.neoforge.client.gui.IConfigScreenFactory.class, (mc, parent) -> new TabModMenu().getModConfigScreenFactory().apply(parent));
        bus.addListener(this::setup);
    }
    private void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            new TabbusoClient().onInitializeClient();
            LogManager.getLogger("Tabbuso").info("[Tabbuso NeoForge] INITIALIZED minecraft=1.21.11 implementation=renderer-1.21.11");
        });
    }
}

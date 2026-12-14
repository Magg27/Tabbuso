package au.magg.tabbuso;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.LoggerFactory;

public final class TabbusoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LoggerFactory.getLogger("Tabbuso").info("[Tabbuso native] minecraft={} implementation=renderer-26.1.1", net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString());
        if (TabProfile.ENABLED) LoggerFactory.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

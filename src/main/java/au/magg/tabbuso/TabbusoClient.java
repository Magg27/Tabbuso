package au.magg.tabbuso;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.LoggerFactory;

public final class TabbusoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (TabProfile.ENABLED) LoggerFactory.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

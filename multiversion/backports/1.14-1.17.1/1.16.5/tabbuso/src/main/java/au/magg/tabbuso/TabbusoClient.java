package au.magg.tabbuso.v1_16_5;

import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;

public final class TabbusoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LogManager.getLogger("Tabbuso").info("[Tabbuso backport] minecraft=1.16.5 implementation=renderer-1.16.5");
        if (TabProfile.ENABLED) LogManager.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

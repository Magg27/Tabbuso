package au.magg.tabbuso.v1_8_1;

import au.magg.tabbuso.core.*;

import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;

public final class TabbusoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LogManager.getLogger("Tabbuso").info("[Tabbuso backport] minecraft=1.8.1 implementation=renderer-1.8.1");
        if (TabProfile.ENABLED) LogManager.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

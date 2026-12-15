package au.magg.tabbuso.v1_12_2;

import au.magg.tabbuso.core.*;

import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;

public final class TabbusoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LogManager.getLogger("Tabbuso").info("[Tabbuso backport] minecraft=1.12.2 implementation=renderer-1.12.2");
        if (TabProfile.ENABLED) LogManager.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

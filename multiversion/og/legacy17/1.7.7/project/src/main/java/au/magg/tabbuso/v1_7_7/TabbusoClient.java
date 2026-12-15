package au.magg.tabbuso.v1_7_7;

import au.magg.tabbuso.core.*;

import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;

public final class TabbusoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LogManager.getLogger("Tabbuso").info("[Tabbuso backport] minecraft=1.7.7 implementation=renderer-1.7.7");
        if (TabProfile.ENABLED) LogManager.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

package au.magg.tabbuso.v1_14_3;

import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;

public final class TabbusoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LogManager.getLogger("Tabbuso").info("[Tabbuso backport] minecraft=1.14.3 implementation=renderer-1.14.3");
        if (TabProfile.ENABLED) LogManager.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

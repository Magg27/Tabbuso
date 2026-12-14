package au.magg.tabbuso.v1_21_3;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.LoggerFactory;

public final class TabbusoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LoggerFactory.getLogger("Tabbuso").info("[Tabbuso backport] minecraft=1.21.3 implementation=renderer-1.21.3");
        if (TabProfile.ENABLED) LoggerFactory.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

package au.magg.tabbuso.v1_19_4;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.LoggerFactory;

public final class TabbusoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LoggerFactory.getLogger("Tabbuso").info("[Tabbuso backport] minecraft=1.19.4 implementation=renderer-1.19.4");
        if (TabProfile.ENABLED) LoggerFactory.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

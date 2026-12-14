package au.magg.tabbuso;

import net.fabricmc.api.ClientModInitializer;
import org.slf4j.LoggerFactory;

public final class TabbusoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LoggerFactory.getLogger("Tabbuso").info("[Tabbuso backport] minecraft=1.21.10 implementation=renderer-1.21.10");
        if (TabProfile.ENABLED) LoggerFactory.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

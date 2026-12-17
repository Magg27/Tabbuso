package au.magg.tabbuso;

import org.slf4j.LoggerFactory;

public final class TabbusoClient {
    public void onInitializeClient() {
        LoggerFactory.getLogger("Tabbuso").info("[Tabbuso backport] minecraft=1.21.8 implementation=renderer-1.21.8");
        if (TabProfile.ENABLED) LoggerFactory.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

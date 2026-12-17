package au.magg.tabbuso;

import org.slf4j.LoggerFactory;

public final class TabbusoClient {
    public void onInitializeClient() {
        LoggerFactory.getLogger("Tabbuso").info("[Tabbuso backport] minecraft=1.20.6 implementation=renderer-1.20.6");
        if (TabProfile.ENABLED) LoggerFactory.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

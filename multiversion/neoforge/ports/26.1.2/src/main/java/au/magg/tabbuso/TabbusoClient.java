package au.magg.tabbuso;

import org.slf4j.LoggerFactory;

public final class TabbusoClient {
    public void onInitializeClient() {
        LoggerFactory.getLogger("Tabbuso").info("[Tabbuso native] minecraft={} implementation=renderer-26.1.2", au.magg.tabbuso.NeoPlatform.modVersion("minecraft"));
        if (TabProfile.ENABLED) LoggerFactory.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

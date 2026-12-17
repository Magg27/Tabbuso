package au.magg.tabbuso;

import org.slf4j.LoggerFactory;

public final class TabbusoClient {
    public void onInitializeClient() {
        if (TabProfile.ENABLED) LoggerFactory.getLogger("Tabbuso").info("Tabbuso profiling enabled");
    }
}

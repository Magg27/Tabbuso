package au.magg.tabbuso.bootstrap;
import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;
public final class ClientBootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LogManager.getLogger("Tabbuso").info("[Tabbuso universal] minecraft=" + VersionGate.version() + " implementation=" + VersionGate.implementation() + " java=" + System.getProperty("java.version"));
        if (!VersionGate.baseline()) return;
        try {
            Class.forName("au.magg.tabbuso.TabbusoClient").asSubclass(ClientModInitializer.class).getDeclaredConstructor().newInstance().onInitializeClient();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Tabbuso 1.21.11 renderer initialisation failed", e);
        }
    }
}

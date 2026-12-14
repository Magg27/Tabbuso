package au.magg.tabbuso.bootstrap;
import net.fabricmc.api.ClientModInitializer;
import org.apache.logging.log4j.LogManager;
public final class ClientBootstrap implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LogManager.getLogger("Tabbuso").info("[Tabbuso universal] minecraft=" + VersionGate.version() + " implementation=" + VersionGate.implementation() + " java=" + System.getProperty("java.version"));
        if (!VersionGate.baseline() && !VersionGate.isolatedRenderer()) return;
        try {
            Class.forName(VersionGate.isolatedRenderer() ? "au.magg.tabbuso." + VersionGate.namespace() + ".TabbusoClient" : "au.magg.tabbuso.TabbusoClient").asSubclass(ClientModInitializer.class).getDeclaredConstructor().newInstance().onInitializeClient();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Tabbuso renderer initialisation failed", e);
        }
    }
}

package au.magg.tabbuso.bootstrap;
import net.fabricmc.loader.api.FabricLoader;
public final class VersionGate {
    private static final String VERSION = FabricLoader.getInstance().getModContainer("minecraft").get().getMetadata().getVersion().getFriendlyString();
    private VersionGate() {}
    public static String version() { return VERSION; }
    public static boolean baseline() { return "1.21.11".equals(VERSION); }
    public static boolean nativeNames() { return VERSION.startsWith("26."); }
    public static String implementation() { return baseline() ? "renderer-1.21.11" : "bootstrap-only"; }
}

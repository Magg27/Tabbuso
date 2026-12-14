package au.magg.tabbuso.bootstrap;
import net.fabricmc.loader.api.FabricLoader;
public final class VersionGate {
    private static final String VERSION = FabricLoader.getInstance().getModContainer("minecraft").get().getMetadata().getVersion().getFriendlyString();
    private VersionGate() {}
    public static String version() { return VERSION; }
    public static boolean baseline() { return "1.21.11".equals(VERSION); }
    public static boolean nativeNames() { return VERSION.startsWith("26."); }
    public static boolean nativeRenderer() { return nativeNames() && java.util.Arrays.asList("26.1", "26.1.1", "26.1.2", "26.2", "26.3", "26.4").contains(VERSION); }
    public static String namespace() { return "v" + VERSION.replace('.', '_'); }
    public static String implementation() { return baseline() || nativeRenderer() ? "renderer-" + VERSION : "bootstrap-only"; }
}

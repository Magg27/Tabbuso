package au.magg.tabbuso.bootstrap;
import net.fabricmc.loader.api.FabricLoader;
public final class VersionGate {
    private static final String VERSION = FabricLoader.getInstance().getModContainer("minecraft").get().getMetadata().getVersion().getFriendlyString();
    private VersionGate() {}
    public static String version() { return VERSION; }
    public static boolean baseline() { return "1.21.11".equals(VERSION); }
    public static boolean nativeNames() { return VERSION.startsWith("26."); }
    public static boolean nativeRenderer() { return nativeNames() && java.util.Arrays.asList("26.1", "26.1.1", "26.1.2", "26.2", "26.3", "26.4").contains(VERSION); }
    public static boolean backportRenderer() { return java.util.Arrays.asList("1.18", "1.18.1", "1.18.2", "1.19", "1.19.1", "1.19.2", "1.19.3", "1.19.4", "1.20", "1.20.1", "1.20.2", "1.20.3", "1.20.4", "1.20.5", "1.20.6", "1.21", "1.21.1", "1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6", "1.21.7", "1.21.8", "1.21.9", "1.21.10").contains(VERSION); }
    public static boolean java17Renderer() { return java.util.Arrays.asList("1.18", "1.18.1", "1.18.2", "1.19", "1.19.1", "1.19.2", "1.19.3", "1.19.4", "1.20", "1.20.1", "1.20.2", "1.20.3", "1.20.4").contains(VERSION); }
    public static boolean isolatedRenderer() { return nativeRenderer() || backportRenderer(); }
    public static String namespace() { return "v" + VERSION.replace('.', '_'); }
    public static String implementation() { return baseline() || isolatedRenderer() ? "renderer-" + VERSION : "bootstrap-only"; }
}

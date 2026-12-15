package au.magg.tabbuso.bootstrap;
import net.fabricmc.loader.api.FabricLoader;
public final class VersionGate {
    private static final String VERSION = FabricLoader.getInstance().getModContainer("minecraft").get().getMetadata().getVersion().getFriendlyString();
    private VersionGate() {}
    public static String version() { return VERSION; }
    public static boolean baseline() { return "1.21.11".equals(VERSION); }
    public static boolean nativeNames() { return VERSION.startsWith("26."); }
    public static boolean nativeRenderer() { return nativeNames() && java.util.Arrays.asList("26.1", "26.1.1", "26.1.2", "26.2", "26.3", "26.4").contains(VERSION); }
    public static boolean backportRenderer() { return java.util.Arrays.asList("1.7.2", "1.7.3", "1.7.4", "1.7.5", "1.7.6", "1.7.7", "1.7.8", "1.7.9", "1.7.10", "1.8", "1.8.1", "1.8.2", "1.8.3", "1.8.4", "1.8.5", "1.8.6", "1.8.7", "1.8.8", "1.8.9", "1.9.4", "1.10.2", "1.11.2", "1.12.2", "1.13.2", "1.14", "1.14.1", "1.14.2", "1.14.3", "1.14.4", "1.15", "1.15.1", "1.15.2", "1.16", "1.16.1", "1.16.2", "1.16.3", "1.16.4", "1.16.5", "1.17", "1.17.1", "1.18", "1.18.1", "1.18.2", "1.19", "1.19.1", "1.19.2", "1.19.3", "1.19.4", "1.20", "1.20.1", "1.20.2", "1.20.3", "1.20.4", "1.20.5", "1.20.6", "1.21", "1.21.1", "1.21.2", "1.21.3", "1.21.4", "1.21.5", "1.21.6", "1.21.7", "1.21.8", "1.21.9", "1.21.10").contains(VERSION); }
    public static boolean java8Renderer() { return backportRenderer() && (java.util.Arrays.asList("1.7.2", "1.7.3", "1.7.4", "1.7.5", "1.7.6", "1.7.7", "1.7.8", "1.7.9", "1.7.10", "1.8", "1.8.1", "1.8.2", "1.8.3", "1.8.4", "1.8.5", "1.8.6", "1.8.7", "1.8.8", "1.8.9", "1.9.4", "1.10.2", "1.11.2", "1.12.2", "1.13.2").contains(VERSION) || VERSION.startsWith("1.14") || VERSION.startsWith("1.15") || VERSION.startsWith("1.16")); }
    public static boolean java16Renderer() { return "1.17".equals(VERSION) || "1.17.1".equals(VERSION); }
    public static boolean java17Renderer() { return java.util.Arrays.asList("1.18", "1.18.1", "1.18.2", "1.19", "1.19.1", "1.19.2", "1.19.3", "1.19.4", "1.20", "1.20.1", "1.20.2", "1.20.3", "1.20.4").contains(VERSION); }
    public static boolean isolatedRenderer() { return nativeRenderer() || backportRenderer(); }
    public static String namespace() { return "v" + VERSION.replace('.', '_'); }
    public static String implementation() { return baseline() || isolatedRenderer() ? "renderer-" + VERSION : "bootstrap-only"; }
}

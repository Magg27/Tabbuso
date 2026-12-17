package au.magg.tabbuso.neo.bootstrap;

import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

public final class NeoRoute {
    private static final String PREFIX = loaderPrefix();
    private static String selected;
    private NeoRoute() {}
    private static String loaderPrefix() {
        for (String p : new String[]{"net.neoforged", "net.minecraftforge"}) {
            try { Class.forName(p + ".fml.loading.FMLLoader", false, NeoRoute.class.getClassLoader()); return p; }
            catch (ClassNotFoundException e) {}
        }
        return null;
    }
    public static boolean active() { return PREFIX != null; }
    public static String prefix() { if (!active()) throw new IllegalStateException("No FML loader"); return PREFIX; }
    private static Object invoke(Class<?> c, Object receiver, String name) throws ReflectiveOperationException {
        return c.getMethod(name).invoke(receiver);
    }
    private static Class<?> loader() throws ClassNotFoundException { return Class.forName(prefix() + ".fml.loading.FMLLoader", false, NeoRoute.class.getClassLoader()); }
    public static boolean client() {
        if (!active()) return false;
        try {
            Class<?> e = Class.forName(prefix() + ".fml.loading.FMLEnvironment", false, NeoRoute.class.getClassLoader());
            return "CLIENT".equals(String.valueOf(e.getField("dist").get(null)));
        } catch (ReflectiveOperationException e) {
            try {
                Class<?> c = loader();
                Object d;
                try { d = invoke(c, null, "getDist"); }
                catch (ReflectiveOperationException | NullPointerException ex) { d = invoke(c, invoke(c, null, "getCurrent"), "getDist"); }
                return "CLIENT".equals(String.valueOf(d));
            } catch (ReflectiveOperationException | NullPointerException ex) { throw new IllegalStateException("Cannot determine FML side", ex); }
        }
    }
    static String resource(String name) throws IOException {
        try (InputStream in = NeoRoute.class.getResourceAsStream("/" + name)) {
            if (in == null) throw new FileNotFoundException(name);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int n;
            while ((n = in.read(buffer)) != -1) bytes.write(buffer, 0, n);
            return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        }
    }
    private static String detectVersion() {
        try {
            Class<?> c = loader();
            for (String name : new String[]{"versionInfo", "getVersionInfo"}) {
                try {
                    Method method = c.getMethod(name);
                    Object receiver = Modifier.isStatic(method.getModifiers()) ? null : invoke(c, null, "getCurrent");
                    Object info = method.invoke(receiver);
                    Object version = invoke(info.getClass(), info, "mcVersion");
                    if (version != null) return version.toString();
                } catch (ReflectiveOperationException | NullPointerException e) {}
            }
        } catch (ClassNotFoundException e) {}
        Matcher arg = Pattern.compile("(?:^|\\s)--fml\\.mcVersion(?:=|\\s+)([0-9.]+)(?:\\s|$)").matcher(System.getProperty("sun.java.command", ""));
        if (arg.find()) return arg.group(1);
        try {
            Matcher m = Pattern.compile("\\\"id\\\"\\s*:\\s*\\\"([0-9.]+)\\\"").matcher(resource("version.json"));
            if (m.find()) return m.group(1);
        } catch (IOException e) {}
        throw new IllegalStateException("Cannot determine FML Minecraft version");
    }
    public static synchronized String version() {
        if (selected == null) {
            String v = detectVersion();
            try {
                if (!Arrays.asList(resource("tabbuso-neo-versions.txt").split("\\R")).contains(v)) throw new IllegalStateException("Unsupported FML version " + v);
            } catch (IOException e) { throw new IllegalStateException(e); }
            selected = v;
            System.out.println("[Tabbuso universal NeoForge] SELECTED minecraft=" + v);
        }
        return selected;
    }
    public static String namespace() { return "v" + version().replace('.', '_'); }
}

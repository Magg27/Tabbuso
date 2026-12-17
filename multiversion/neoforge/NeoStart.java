package au.magg.tabbuso.neo.bootstrap;

import java.lang.reflect.*;
import java.util.Optional;

public final class NeoStart {
    private NeoStart() {}
    public static void start() {
        if (!NeoRoute.client()) return;
        try {
            String v = NeoRoute.version();
            ClassLoader loader = NeoStart.class.getClassLoader();
            Class<?> delegate = Class.forName("au.magg.tabbuso.neo." + NeoRoute.namespace() + ".NeoTabbuso", true, loader);
            Constructor<?>[] constructors = delegate.getConstructors();
            if (constructors.length != 1) throw new IllegalStateException("Invalid NeoForge delegate constructors");
            Constructor<?> c = constructors[0];
            if (c.getParameterCount() == 0) c.newInstance();
            else if (c.getParameterCount() == 2) {
                String fml = NeoRoute.prefix() + ".fml.";
                Class<?> list = Class.forName(fml + "ModList", true, loader);
                Object instance = list.getMethod("get").invoke(null);
                Optional<?> found = (Optional<?>) list.getMethod("getModContainerById", String.class).invoke(instance, "tabbuso");
                Object container = found.orElseThrow(() -> new IllegalStateException("Tabbuso container not available"));
                Class<?> containerType = Class.forName(fml + "ModContainer", false, loader);
                Object bus = containerType.getMethod("getEventBus").invoke(container);
                Class<?>[] types = c.getParameterTypes();
                if (!types[0].isInstance(bus) || !types[1].isInstance(container)) throw new IllegalStateException("Unexpected NeoForge delegate constructor");
                c.newInstance(bus, container);
            } else throw new IllegalStateException("Unsupported NeoForge delegate constructor");
            System.out.println("[Tabbuso universal NeoForge] DISPATCHED minecraft=" + v);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("NeoForge startup dispatch failed", e); }
    }
}

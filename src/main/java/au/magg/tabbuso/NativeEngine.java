package au.magg.tabbuso;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

public final class NativeEngine {
    private NativeEngine() {}

    public static Backend backend() {
        return Holder.BACKEND;
    }

    private static final class Holder {
        private static final Backend BACKEND = initialize();
    }

    private static Backend initialize() {
        String requested = System.getProperty("tabbuso.backend", "java");
        if (requested.equals("java")) return checked(new JavaBackend());
        if (!requested.equals("auto") && !requested.equals("jni") && !requested.equals("panama")) {
            throw new IllegalArgumentException("Unknown backend: " + requested);
        }
        loadLibrary();
        if (!requested.equals("jni") && Runtime.version().feature() >= 22) {
            try {
                var type = Class.forName("au.magg.tabbuso.PanamaBackend");
                return checked((Backend) type.getConstructor().newInstance());
            } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
                if (requested.equals("panama")) {
                    throw new IllegalStateException("Panama unavailable", error);
                }
                System.err.println("Tabbuso: Panama unavailable; using JNI: " + error);
            }
        }
        if (requested.equals("panama")) {
            throw new IllegalStateException("Stable Panama requires Java 22 or newer");
        }
        return checked(new JniBackend());
    }

    private static Backend checked(Backend backend) {
        if (backend.abiVersion() != 2) {
            throw new IllegalStateException("Unsupported native ABI");
        }
        return backend;
    }

    private static void loadLibrary() {
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        String arch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);
        String platform = os.contains("linux") ? "linux" : os.contains("mac") ? "macos" : os.contains("windows") ? "windows" : "unknown";
        String cpu = switch (arch) {
            case "amd64", "x86_64" -> "x86_64";
            case "aarch64", "arm64" -> "aarch64";
            default -> arch;
        };
        String file = System.mapLibraryName("tabbuso");
        String resource = "/natives/" + platform + "-" + cpu + "/" + file;
        try (var input = NativeEngine.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("Native library not bundled for " + platform + "-" + cpu);
            }
            Path directory = Files.createTempDirectory("tabbuso-");
            directory.toFile().deleteOnExit();
            Path library = directory.resolve(file);
            library.toFile().deleteOnExit();
            Files.copy(input, library);
            System.load(library.toAbsolutePath().toString());
        } catch (IOException error) {
            throw new IllegalStateException("Could not extract native library", error);
        }
    }
}

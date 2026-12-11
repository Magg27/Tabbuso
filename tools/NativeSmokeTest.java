import com.magg27.tabbuso.NativeEngine;

public class NativeSmokeTest {
    public static void main(String[] args) {
        var backend = NativeEngine.backend();
        long result = backend.layout(101, 0, 20, 0, 5);
        int columns = (int) (result >>> 32);
        int rows = (int) result;
        System.out.printf("Java %s: %s, ABI %d, layout %d columns x %d rows%n", Runtime.version(), backend.name(), backend.abiVersion(), columns, rows);
        if (!backend.name().equals(args[0]) || backend.abiVersion() != 2 || columns != 6 || rows != 17) {
            throw new AssertionError("Native smoke test failed");
        }
        if (backend.layout(0, 0, 40, 0, 5) != 0) {
            throw new AssertionError("Empty layout failed");
        }
        System.out.println("PASS");
    }
}

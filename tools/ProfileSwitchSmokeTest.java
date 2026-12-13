import au.magg.tabbuso.TabProfile;

public final class ProfileSwitchSmokeTest {
    public static void main(String[] args) {
        boolean expected = args.length != 0 && Boolean.parseBoolean(args[0]);
        if (TabProfile.ENABLED != expected) throw new AssertionError("Profiling switch mismatch");
        System.out.println("Profiling enabled=" + TabProfile.ENABLED + " PASS");
    }
}

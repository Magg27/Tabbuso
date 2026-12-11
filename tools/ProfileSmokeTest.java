import com.magg27.tabbuso.TabProfile;

public final class ProfileSmokeTest {
    public static void main(String[] args) {
        var profile = new TabProfile();
        long start = 1_000_000_000L;
        for (int i = 0; i < 500; i++) {
            long now = start + i * 10_000_000L;
            profile.begin(now);
            profile.collectBegin(now + 100_000);
            profile.collectEnd(now + 300_000, 300);
            if (profile.end(now + 2_000_000) != null) {
                throw new AssertionError("Unexpected early report");
            }
        }
        String result = profile.close();
        if (result == null || !result.contains("frames=500 fps=100.0 frame_avg_ms=10.000 tab_cpu_avg_ms=2.000 tab_cpu_max_ms=2.000 collect_avg_ms=0.200 collect_calls=500 players_avg=300.0 players_min=300 players_max=300")) {
            throw new AssertionError(result);
        }
        if (profile.close() != null) {
            throw new AssertionError("Empty close produced report");
        }
        profile.begin(start + 10_000_000_000L);
        String report = profile.end(start + 15_000_000_000L);
        if (report == null || !report.contains("frames=1") || !report.contains("collect_calls=0")) {
            throw new AssertionError(report);
        }
        profile.close();
        System.out.println(result);
        System.out.println("Profile smoke test passed");
    }
}

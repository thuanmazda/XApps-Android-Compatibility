package io.github.leekin2.xgoogle;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Regression & accuracy verification for Google Maps location offset fix (Gcj02 + WgsRegions),
 * TimelineHooks zero-perturbation guards, LocationHooks Android 13 GeocoderProxy deoptimization,
 * and PasskeyHooks SecurityCenter API 33 / descriptor fix.
 */
public final class MapsLocationHotfixTest {

    private record CoordCheck(String name, double lat, double lng, boolean expectedMainland, boolean expectedWgsRegion) { }

    public static void main(String[] args) throws Exception {
        System.out.println("Starting MapsLocationHotfixTest...");
        testBoundaryCoordinates();
        testInvalidCoordinates();
        testHookContracts();
        System.out.println("ALL MAPS LOCATION HOTFIX TESTS PASSED.");
    }

    private static void testBoundaryCoordinates() {
        CoordCheck[] checks = {
            // Vietnam (must NEVER shift)
            new CoordCheck("HCMC central", 10.7769, 106.7009, false, false),
            new CoordCheck("HCMC Tan Binh", 10.8231, 106.6297, false, false),
            new CoordCheck("Hanoi", 21.0285, 105.8542, false, false),
            new CoordCheck("Haiphong", 20.8449, 106.6881, false, false),
            new CoordCheck("Da Nang", 16.0544, 108.2022, false, false),
            new CoordCheck("Can Tho", 10.0452, 105.7469, false, false),
            new CoordCheck("Phu Quoc", 10.227, 103.963, false, false),
            new CoordCheck("Mong Cai", 21.527, 107.966, false, false),
            new CoordCheck("Lang Son city", 21.853, 106.761, false, false),
            new CoordCheck("Dong Dang", 21.946, 106.697, false, false),
            new CoordCheck("Cao Bang city", 22.665, 106.257, false, false),
            new CoordCheck("Ha Giang city", 22.823, 104.984, false, false),
            new CoordCheck("Lung Cu", 23.363, 105.316, false, false),
            new CoordCheck("Lao Cai city", 22.485, 103.975, false, false),
            new CoordCheck("Dien Bien Phu", 21.386, 103.023, false, false),
            new CoordCheck("Hoang Sa", 16.5, 112.0, false, false),
            new CoordCheck("Truong Sa", 10.0, 114.5, false, false),

            // Neighboring & global non-Mainland (must NEVER shift)
            new CoordCheck("Bangkok", 13.7563, 100.5018, false, false),
            new CoordCheck("Singapore", 1.3521, 103.8198, false, false),
            new CoordCheck("Jakarta", -6.2088, 106.8456, false, false),
            new CoordCheck("Manila", 14.5995, 120.9842, false, false),
            new CoordCheck("New Delhi", 28.6139, 77.2090, false, false),
            new CoordCheck("Thimphu", 27.4728, 89.6393, false, false),
            new CoordCheck("Kathmandu", 27.7172, 85.3240, false, false),
            new CoordCheck("Ulaanbaatar", 47.8864, 106.9057, false, false),
            new CoordCheck("Tokyo", 35.6762, 139.6503, false, false),
            new CoordCheck("Seoul", 37.5665, 126.9780, false, false),

            // Hong Kong, Macao, Taiwan WGS-84 exclusions (must NEVER shift)
            new CoordCheck("Taipei", 25.033, 121.565, false, true),
            new CoordCheck("Hong Kong Kowloon", 22.3193, 114.1694, false, true),
            new CoordCheck("Macao", 22.1987, 113.5439, false, true),
            new CoordCheck("Taiwan Taiping", 10.377, 114.365, false, true),
            new CoordCheck("Kinmen", 24.449, 118.376, false, true),
            new CoordCheck("Matsu", 26.158, 119.939, false, true),

            // Mainland China & Hainan (MUST shift)
            new CoordCheck("Beijing", 39.9042, 116.4074, true, false),
            new CoordCheck("Shanghai", 31.2304, 121.4737, true, false),
            new CoordCheck("Guangzhou", 23.1291, 113.2644, true, false),
            new CoordCheck("Shenzhen", 22.5431, 114.0579, true, false),
            new CoordCheck("Zhuhai", 22.271, 113.5767, true, false),
            new CoordCheck("Dongxing", 21.547, 107.971, true, false),
            new CoordCheck("Pingxiang", 22.108, 106.758, true, false),
            new CoordCheck("Hekou", 22.507, 103.964, true, false),
            new CoordCheck("Kunming", 25.0389, 102.7183, true, false),
            new CoordCheck("Nanning", 22.8170, 108.3665, true, false),
            new CoordCheck("Haikou", 20.0440, 110.1999, true, false),
            new CoordCheck("Sanya", 18.2528, 109.5119, true, false),
            new CoordCheck("Chengdu", 30.5728, 104.0668, true, false),
            new CoordCheck("Xi'an", 34.3416, 108.9398, true, false),
            new CoordCheck("Wuhan", 30.5928, 114.3055, true, false),
            new CoordCheck("Harbin", 45.8038, 126.5350, true, false),
            new CoordCheck("Urumqi", 43.8256, 87.6168, true, false),
            new CoordCheck("Kashgar", 39.4677, 75.9898, true, false),
            new CoordCheck("Lhasa", 29.6500, 91.1000, true, false),
            new CoordCheck("Dalian", 38.9140, 121.6147, true, false),
            new CoordCheck("Qingdao", 36.0671, 120.3826, true, false),
            new CoordCheck("Xiamen", 24.4798, 118.0894, true, false),
            new CoordCheck("Chongming", 31.622, 121.397, true, false),
            new CoordCheck("Zhoushan", 29.985, 122.207, true, false),
        };

        for (CoordCheck c : checks) {
            boolean applies = Gcj02.applies(c.lat(), c.lng());
            if (applies != c.expectedMainland()) {
                throw new AssertionError("Gcj02.applies mismatch for " + c.name() + " (" + c.lat() + ", " + c.lng()
                        + "): got " + applies + ", expected " + c.expectedMainland());
            }
            boolean inWgs = WgsRegions.contains(c.lat(), c.lng());
            if (inWgs != c.expectedWgsRegion()) {
                throw new AssertionError("WgsRegions.contains mismatch for " + c.name() + ": got " + inWgs
                        + ", expected " + c.expectedWgsRegion());
            }
            double[] shifted = Gcj02.shift(c.lat(), c.lng());
            if (!c.expectedMainland()) {
                if (shifted[0] != c.lat() || shifted[1] != c.lng()) {
                    throw new AssertionError("Non-mainland coordinate perturbed for " + c.name() + ": "
                            + shifted[0] + "," + shifted[1]);
                }
            } else {
                double dLat = Math.abs(shifted[0] - c.lat());
                double dLng = Math.abs(shifted[1] - c.lng());
                if (dLat < 1e-4 && dLng < 1e-4) {
                    throw new AssertionError("Mainland coordinate was not shifted for " + c.name());
                }
            }
        }
        System.out.println("  PASS: All " + checks.length + " boundary and region coordinate checks passed.");
    }

    private static void testInvalidCoordinates() {
        if (Gcj02.applies(0.0, 0.0)) throw new AssertionError("(0,0) must not apply");
        if (Gcj02.applies(Double.NaN, 116.4)) throw new AssertionError("NaN lat must not apply");
        if (Gcj02.applies(39.9, Double.POSITIVE_INFINITY)) throw new AssertionError("Inf lng must not apply");
        double[] zero = Gcj02.shift(0.0, 0.0);
        if (zero[0] != 0.0 || zero[1] != 0.0) throw new AssertionError("Zero shift failed");
        double[] nan = Gcj02.shift(Double.NaN, Double.POSITIVE_INFINITY);
        if (!Double.isNaN(nan[0]) || !Double.isInfinite(nan[1])) throw new AssertionError("NaN/Inf shift failed");
        System.out.println("  PASS: Invalid/non-finite coordinate guards passed.");
    }

    private static void testHookContracts() throws IOException {
        String timeline = read("xgoogle/src/main/java/io/github/leekin2/xgoogle/TimelineHooks.java");
        check(timeline.contains("!Gcj02.applies(lat, lng)) return value;"),
                "TimelineHooks.shifted must return original value untouched when !Gcj02.applies");
        check(timeline.contains("if (!Gcj02.applies(lat, lng)) return chain.proceed();"),
                "TimelineHooks.shiftTimelinePoints must proceed untouched when !Gcj02.applies");

        String location = read("xgoogle/src/main/java/io/github/leekin2/xgoogle/LocationHooks.java");
        check(location.contains("com.android.server.location.GeocoderProxy"),
                "LocationHooks must deoptimize Android 13 GeocoderProxy");
        check(location.contains("com.android.server.location.provider.proxy.ProxyLocationProvider")
                        && location.contains("com.android.server.location.provider.proxy.ProxyGeocodeProvider"),
                "LocationHooks must retain ProxyLocationProvider and ProxyGeocodeProvider");
        check(location.contains("method.getName().startsWith(\"create\")")
                        && location.contains("hooks.deoptimize(method)"),
                "LocationHooks must deoptimize create* callers (including createAndRegister and create)");

        String passkey = read("xgoogle/src/main/java/io/github/leekin2/xgoogle/PasskeyHooks.java");
        int hookSecIdx = passkey.indexOf("private static void hookSecurity(");
        check(hookSecIdx >= 0, "PasskeyHooks.hookSecurity missing");
        String hookSec = passkey.substring(hookSecIdx);
        check(hookSec.contains("!AndroidVersionCompat.supportsCredentialManager()"),
                "PasskeyHooks.hookSecurity must guard on AndroidVersionCompat.supportsCredentialManager()");
        check(hookSec.contains("helper.get(0).getDescriptor()") && !hookSec.contains("helper.get(0).toString()"),
                "PasskeyHooks.hookSecurity must pass helper.get(0).getDescriptor() (not toString()) to MethodMatcher.addInvoke");
        System.out.println("  PASS: TimelineHooks, LocationHooks, and PasskeyHooks contracts verified.");
    }

    private static String read(String relativePath) throws IOException {
        Path path = Paths.get(relativePath);
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}

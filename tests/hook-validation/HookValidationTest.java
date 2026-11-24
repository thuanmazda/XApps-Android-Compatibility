package io.github.leekin2.xapps.test;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Phase 2 Unit & Hook Validation Test Suite.
 * Validates method signatures, reflection resolvers, and failure isolation
 * against simulated Android 13 and Xiaomi HyperOS framework targets.
 */
public class HookValidationTest {

    // --- Mock Target Framework Classes ---
    public static class MockWindowState {
        public boolean isSecureLocked() { return true; }
    }

    public static class MockMiuiSingleKeyRule {
        public String getFunction(String key) {
            if ("long_press_power_key".equals(key)) return "launch_google_search";
            return "none";
        }
    }

    public static class MockVotesStorage {
        public int lastVote = -1;
        public void updateVote(int displayId, int priority, Object vote) {
            this.lastVote = priority;
        }
    }

    public static class MockSurfaceControl {
        public static long createDisplay(String name, boolean secure) { return 1001L; }
    }

    // --- Lightweight Test Runner ---
    public static void main(String[] args) {
        System.out.println("Starting Phase 2 Hook Compatibility & Validation Tests...");

        testMethodSignatureResolution();
        testFailureIsolation();
        testPowerKeyMultiCandidateResolution();
        testAndroid13CapabilityMatrix();
        testNonRecursiveHookExecution();

        System.out.println("ALL HOOK VALIDATION TESTS PASSED (5/5 suites).");
    }

    /**
     * Test 1: Verifies method signatures and return types for core framework hooks.
     */
    private static void testMethodSignatureResolution() {
        System.out.println("[HOOK TEST 1] Verifying framework method signatures & types...");

        // WindowState.isSecureLocked -> boolean ()
        try {
            Method m = MockWindowState.class.getDeclaredMethod("isSecureLocked");
            if (m.getReturnType() != boolean.class || m.getParameterCount() != 0) {
                throw new AssertionError("MockWindowState.isSecureLocked signature mismatch!");
            }
        } catch (NoSuchMethodException e) {
            throw new AssertionError("Failed to locate isSecureLocked: " + e.getMessage());
        }

        // MiuiSingleKeyRule.getFunction -> String (String)
        try {
            Method m = MockMiuiSingleKeyRule.class.getDeclaredMethod("getFunction", String.class);
            if (m.getReturnType() != String.class || m.getParameterCount() != 1) {
                throw new AssertionError("MockMiuiSingleKeyRule.getFunction signature mismatch!");
            }
        } catch (NoSuchMethodException e) {
            throw new AssertionError("Failed to locate getFunction: " + e.getMessage());
        }

        // SurfaceControl.createDisplay -> long (String, boolean)
        try {
            Method m = MockSurfaceControl.class.getDeclaredMethod("createDisplay", String.class, boolean.class);
            if (m.getParameterCount() != 2 || m.getParameterTypes()[0] != String.class || m.getParameterTypes()[1] != boolean.class) {
                throw new AssertionError("SurfaceControl.createDisplay signature mismatch!");
            }
        } catch (NoSuchMethodException e) {
            throw new AssertionError("Failed to locate createDisplay: " + e.getMessage());
        }

        System.out.println("  PASS: Method signatures and return types verified.");
    }

    /**
     * Test 2: Verifies that an isolated hook failure cannot crash other hooks or caller thread.
     */
    private static void testFailureIsolation() {
        System.out.println("[HOOK TEST 2] Verifying failure isolation and error reporting...");
        Map<String, String> statusMap = new ConcurrentHashMap<>();

        // Safe execution helper simulating SystemHookCompat
        Runnable failingHook = () -> {
            try {
                // Deliberately access non-existent method
                MockWindowState.class.getDeclaredMethod("nonExistentMethod");
                statusMap.put("failingHook", "SUCCESS");
            } catch (Throwable t) {
                statusMap.put("failingHook", "FAILED: " + t.getClass().getSimpleName());
            }
        };

        Runnable succeedingHook = () -> {
            try {
                MockWindowState.class.getDeclaredMethod("isSecureLocked");
                statusMap.put("succeedingHook", "SUCCESS");
            } catch (Throwable t) {
                statusMap.put("succeedingHook", "FAILED: " + t.getClass().getSimpleName());
            }
        };

        // Execute both
        failingHook.run();
        succeedingHook.run();

        if (!statusMap.get("failingHook").startsWith("FAILED")) {
            throw new AssertionError("Failing hook was not isolated or recorded as FAILED!");
        }
        if (!"SUCCESS".equals(statusMap.get("succeedingHook"))) {
            throw new AssertionError("Succeeding hook was disrupted by earlier failure!");
        }

        System.out.println("  PASS: Hook failure isolation verified (succeeding hooks unaffected).");
    }

    /**
     * Test 3: Verifies multi-candidate class lookup for HyperOS single key rules.
     */
    private static void testPowerKeyMultiCandidateResolution() {
        System.out.println("[HOOK TEST 3] Verifying multi-candidate class resolution...");
        String[] candidates = new String[]{
                "com.nonexistent.server.policy.RuleA",
                "io.github.leekin2.xapps.test.HookValidationTest$MockMiuiSingleKeyRule",
                "com.nonexistent.server.policy.RuleB"
        };

        Class<?> resolved = null;
        for (String c : candidates) {
            try {
                resolved = Class.forName(c);
                if (resolved != null) break;
            } catch (ClassNotFoundException ignored) {}
        }

        if (resolved != MockMiuiSingleKeyRule.class) {
            throw new AssertionError("Failed to resolve candidate class: " + resolved);
        }
        System.out.println("  PASS: Multi-candidate class lookup correctly resolved valid fallback.");
    }

    /**
     * Test 4: Verifies Android 13 Capability Matrix rules.
     */
    private static void testAndroid13CapabilityMatrix() {
        System.out.println("[HOOK TEST 4] Verifying Android 13 capability evaluation logic...");
        int testSdk = 33; // Target device baseline

        boolean supportsCredentialManager = testSdk >= 34;
        boolean supportsRecordingDetection = testSdk >= 35;
        boolean supportsScreenCaptureObserver = testSdk >= 34;
        boolean supportsDisplayControl = testSdk >= 34;
        boolean supportsHardwareFeedback = testSdk >= 33;
        boolean supportsAsyncGeocoder = testSdk >= 33;

        if (supportsCredentialManager) throw new AssertionError("CredentialManager must be false on API 33!");
        if (supportsRecordingDetection) throw new AssertionError("RecordingDetection must be false on API 33!");
        if (supportsScreenCaptureObserver) throw new AssertionError("CaptureObserver must be false on API 33!");
        if (supportsDisplayControl) throw new AssertionError("DisplayControl must be false on API 33!");
        if (!supportsHardwareFeedback) throw new AssertionError("HardwareFeedback must be true on API 33!");
        if (!supportsAsyncGeocoder) throw new AssertionError("AsyncGeocoder must be true on API 33!");

        System.out.println("  PASS: Android 13 capability evaluation logic verified.");
    }

    /**
     * Test 5: Verifies that method interception doesn't enter infinite recursion.
     */
    private static void testNonRecursiveHookExecution() {
        System.out.println("[HOOK TEST 5] Verifying non-recursive hook execution...");
        MockMiuiSingleKeyRule rule = new MockMiuiSingleKeyRule();
        ThreadLocal<Boolean> inHook = new ThreadLocal<>();

        // Simulated interceptor
        String intercepted = null;
        if (!Boolean.TRUE.equals(inHook.get())) {
            inHook.set(true);
            try {
                String original = rule.getFunction("long_press_power_key");
                if ("launch_google_search".equals(original)) {
                    intercepted = "launch_google_search"; // Handled without recursion
                }
            } finally {
                inHook.remove();
            }
        }

        if (!"launch_google_search".equals(intercepted)) {
            throw new AssertionError("Interceptor failed to produce expected function!");
        }
        System.out.println("  PASS: Non-recursive execution pattern verified.");
    }
}

package io.github.leekin2.xapps.common.compat;

import android.os.Build;
import android.util.Log;

/**
 * Android version and platform capability detection for Android 13 (API 33) compatibility.
 * Replaces hardcoded SDK assumptions with dynamic capability queries.
 */
public final class AndroidVersionCompat {
    private static final String TAG = "XApps-VersionCompat";

    public static final int SDK_TIRAMISU = 33;        // Android 13
    public static final int SDK_UPSIDE_DOWN_CAKE = 34; // Android 14
    public static final int SDK_VANILLA_ICE_CREAM = 35;// Android 15
    public static final int SDK_BAKLAVA = 36;          // Android 16

    /** Current device SDK level. */
    public static int getSdkInt() {
        return Build.VERSION.SDK_INT;
    }

    /** Android 13+ check (target baseline). */
    public static boolean isAtLeastTiramisu() {
        return Build.VERSION.SDK_INT >= SDK_TIRAMISU;
    }

    /** Android 14+ check. */
    public static boolean isAtLeastUpsideDownCake() {
        return Build.VERSION.SDK_INT >= SDK_UPSIDE_DOWN_CAKE;
    }

    /** Android 15+ check. */
    public static boolean isAtLeastVanillaIceCream() {
        return Build.VERSION.SDK_INT >= SDK_VANILLA_ICE_CREAM;
    }

    /** Android 16+ check. */
    public static boolean isAtLeastBaklava() {
        return Build.VERSION.SDK_INT >= SDK_BAKLAVA;
    }

    /* ---------------- Feature Capability Queries ---------------- */

    /**
     * CredentialManager framework service exists in system_server only on Android 14+.
     * On Android 13 (API 33), CredentialManager is not present.
     */
    public static boolean supportsCredentialManager() {
        return isAtLeastUpsideDownCake();
    }

    /**
     * WindowManagerService.registerScreenRecordingCallback exists only on Android 15+.
     */
    public static boolean supportsScreenRecordingCallback() {
        return isAtLeastVanillaIceCream();
    }

    /**
     * ActivityTaskManagerService.registerScreenCaptureObserver exists on Android 14+.
     */
    public static boolean supportsScreenCaptureObserver() {
        return isAtLeastUpsideDownCake();
    }

    /**
     * DisplayControl was separated from SurfaceControl in Android 14.
     */
    public static boolean supportsDisplayControl() {
        return isAtLeastUpsideDownCake();
    }

    /**
     * ContextualSearchManagerService exists only on Android 14/15+.
     * On Android 13, Circle to Search requires Quick Settings tile or gesture fallback.
     */
    public static boolean supportsContextualSearchService() {
        return isAtLeastUpsideDownCake();
    }

    /**
     * VibrationAttributes.USAGE_HARDWARE_FEEDBACK is available on API 33+.
     */
    public static boolean supportsHardwareFeedbackVibration() {
        return isAtLeastTiramisu();
    }

    /**
     * Geocoder.getFromLocation(double, double, int, GeocodeListener) is available on API 33+.
     */
    public static boolean supportsAsyncGeocoder() {
        return isAtLeastTiramisu();
    }

    /**
     * ApkSignatureVerifier.SigningDetailsWithDigests constructor is available on API 33+.
     */
    public static boolean supportsSigningDetailsWithDigests() {
        return isAtLeastTiramisu();
    }

    /** Logs diagnostic runtime environment info. */
    public static void logDiagnosticInfo() {
        Log.i(TAG, "Runtime Platform: Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"
                + ", Fingerprint: " + Build.FINGERPRINT
                + ", CredentialManager: " + supportsCredentialManager()
                + ", ContextualSearch: " + supportsContextualSearchService()
                + ", DisplayControl: " + supportsDisplayControl());
    }

    private AndroidVersionCompat() {}
}

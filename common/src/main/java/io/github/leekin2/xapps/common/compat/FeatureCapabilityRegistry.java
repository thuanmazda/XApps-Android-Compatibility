package io.github.leekin2.xapps.common.compat;

import android.os.Build;
import android.util.Log;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central registry for feature capability detection, classification, and runtime status tracking.
 * Implements capability-based feature management rather than static OS assumptions.
 */
public final class FeatureCapabilityRegistry {
    private static final String TAG = "XApps-CapabilityRegistry";

    public enum CompatibilityCategory {
        A_COMPATIBLE_NATIVE,
        B_CODE_ADAPTATION,
        C_ALTERNATIVE_IMPLEMENTATION,
        D_UNAVAILABLE_OEM_SUPPORT,
        E_HARDWARE_DEPENDENT
    }

    public enum FeatureState {
        ACTIVE,
        FALLBACK_ACTIVE,
        DISABLED_BY_USER,
        UNSUPPORTED_ON_PLATFORM,
        FAILED
    }

    public static final class FeatureDescriptor {
        public final String id;
        public final String name;
        public final String module;
        public final int minApi;
        public final CompatibilityCategory category;
        private FeatureState state;

        public FeatureDescriptor(String id, String name, String module, int minApi, CompatibilityCategory category, FeatureState initialState) {
            this.id = id;
            this.name = name;
            this.module = module;
            this.minApi = minApi;
            this.category = category;
            this.state = initialState;
        }

        public synchronized FeatureState getState() {
            return state;
        }

        public synchronized void setState(FeatureState state) {
            this.state = state;
        }

        public boolean isSupportedOnCurrentDevice() {
            return Build.VERSION.SDK_INT >= minApi;
        }
    }

    private static final Map<String, FeatureDescriptor> sFeatures = new ConcurrentHashMap<>();

    static {
        // Initialize Core Feature Descriptors from Phase 0 Audit
        register(new FeatureDescriptor("xgoogle.passkey", "Google Passkey Hybrid Service", "xgoogle",
                AndroidVersionCompat.SDK_UPSIDE_DOWN_CAKE, CompatibilityCategory.B_CODE_ADAPTATION,
                AndroidVersionCompat.supportsCredentialManager() ? FeatureState.ACTIVE : FeatureState.UNSUPPORTED_ON_PLATFORM));

        register(new FeatureDescriptor("xgoogle.power_assistant", "Power Button Assistant Routing", "xgoogle",
                AndroidVersionCompat.SDK_TIRAMISU, CompatibilityCategory.B_CODE_ADAPTATION, FeatureState.ACTIVE));

        register(new FeatureDescriptor("xgoogle.xiaoai_nav", "XiaoAI Navigation Gesture Redirection", "xgoogle",
                AndroidVersionCompat.SDK_TIRAMISU, CompatibilityCategory.A_COMPATIBLE_NATIVE, FeatureState.ACTIVE));

        register(new FeatureDescriptor("xgoogle.circle_to_search", "Circle to Search Integration", "xgoogle",
                AndroidVersionCompat.SDK_TIRAMISU, CompatibilityCategory.C_ALTERNATIVE_IMPLEMENTATION, FeatureState.FALLBACK_ACTIVE));

        register(new FeatureDescriptor("xgoogle.sound_trigger", "Ok Google DSP Keyphrase Trigger", "xgoogle",
                AndroidVersionCompat.SDK_TIRAMISU, CompatibilityCategory.E_HARDWARE_DEPENDENT, FeatureState.ACTIVE));

        register(new FeatureDescriptor("xsecurity.flag_secure", "FLAG_SECURE Screenshot Bypass", "xsecurity",
                AndroidVersionCompat.SDK_TIRAMISU, CompatibilityCategory.A_COMPATIBLE_NATIVE, FeatureState.ACTIVE));

        register(new FeatureDescriptor("xsecurity.core_patch", "CorePatch Signature & Downgrade Bypass", "xsecurity",
                AndroidVersionCompat.SDK_TIRAMISU, CompatibilityCategory.A_COMPATIBLE_NATIVE, FeatureState.ACTIVE));

        register(new FeatureDescriptor("xsecurity.refresh_rate_power_save", "Unlock 90Hz in Battery Saver", "xsecurity",
                AndroidVersionCompat.SDK_TIRAMISU, CompatibilityCategory.A_COMPATIBLE_NATIVE, FeatureState.ACTIVE));

        register(new FeatureDescriptor("xsecurity.find_device", "Xiaomi Find Device Worldwide Geocoder", "xsecurity",
                AndroidVersionCompat.SDK_TIRAMISU, CompatibilityCategory.A_COMPATIBLE_NATIVE, FeatureState.ACTIVE));

        register(new FeatureDescriptor("xnotify.cross_device", "MiLink Cross-Device Notification Relay", "xnotify",
                AndroidVersionCompat.SDK_TIRAMISU, CompatibilityCategory.A_COMPATIBLE_NATIVE, FeatureState.ACTIVE));
    }

    public static void register(FeatureDescriptor descriptor) {
        sFeatures.put(descriptor.id, descriptor);
    }

    public static FeatureDescriptor get(String featureId) {
        return sFeatures.get(featureId);
    }

    public static boolean isFeatureSupported(String featureId) {
        FeatureDescriptor descriptor = sFeatures.get(featureId);
        return descriptor != null && descriptor.isSupportedOnCurrentDevice();
    }

    public static boolean isFeatureActive(String featureId) {
        FeatureDescriptor descriptor = sFeatures.get(featureId);
        return descriptor != null && (descriptor.getState() == FeatureState.ACTIVE || descriptor.getState() == FeatureState.FALLBACK_ACTIVE);
    }

    public static void updateFeatureState(String featureId, FeatureState newState) {
        FeatureDescriptor descriptor = sFeatures.get(featureId);
        if (descriptor != null) {
            descriptor.setState(newState);
            Log.d(TAG, "Feature [" + featureId + "] state updated to: " + newState);
        }
    }

    public static Map<String, FeatureDescriptor> getAllFeatures() {
        return Collections.unmodifiableMap(sFeatures);
    }

    /** Logs summary of feature capabilities on current runtime. */
    public static void logCapabilityReport() {
        Log.i(TAG, "===== Feature Capability Registry Report =====");
        for (FeatureDescriptor f : sFeatures.values()) {
            Log.i(TAG, String.format("[%s] %s | MinApi: %d | Cat: %s | State: %s",
                    f.id, f.name, f.minApi, f.category, f.getState()));
        }
        Log.i(TAG, "=============================================");
    }

    private FeatureCapabilityRegistry() {}
}

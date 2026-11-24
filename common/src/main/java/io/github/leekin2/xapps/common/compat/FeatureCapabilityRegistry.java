package io.github.leekin2.xapps.common.compat;

import android.os.Build;
import android.util.Log;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central registry for feature capability detection, classification, and runtime status tracking.
 * Implements capability-based feature management rather than static OS assumptions.
 * Extended for Multi-ROM support across MIUI 13, MIUI 14, HyperOS 1, 2, and 3.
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
        public final int maxApi;
        public final Set<RomFamily> supportedRoms;
        public final CompatibilityCategory category;
        private FeatureState state;
        private String warningMessage;

        public FeatureDescriptor(String id, String name, String module, int minApi,
                                 CompatibilityCategory category, FeatureState initialState) {
            this(id, name, module, minApi, 36,
                    EnumSet.of(RomFamily.MIUI_13, RomFamily.MIUI_14, RomFamily.HYPER_OS_1, RomFamily.HYPER_OS_2, RomFamily.HYPER_OS_3),
                    category, initialState, null);
        }

        public FeatureDescriptor(String id, String name, String module, int minApi, int maxApi,
                                 Set<RomFamily> supportedRoms, CompatibilityCategory category,
                                 FeatureState initialState, String warningMessage) {
            this.id = id;
            this.name = name;
            this.module = module;
            this.minApi = minApi;
            this.maxApi = maxApi;
            this.supportedRoms = Collections.unmodifiableSet(EnumSet.copyOf(supportedRoms));
            this.category = category;
            this.state = initialState;
            this.warningMessage = warningMessage;
        }

        public synchronized FeatureState getState() {
            return state;
        }

        public synchronized void setState(FeatureState state) {
            this.state = state;
        }

        public synchronized String getWarningMessage() {
            return warningMessage;
        }

        public synchronized void setWarningMessage(String warning) {
            this.warningMessage = warning;
        }

        public boolean isSupportedOnCurrentDevice() {
            return isSupportedOnRomAndApi(RomDetection.getRomFamily(), Build.VERSION.SDK_INT);
        }

        public boolean isSupportedOnRomAndApi(RomFamily rom, int api) {
            return api >= minApi && api <= maxApi && supportedRoms.contains(rom);
        }
    }

    private static final Map<String, FeatureDescriptor> sFeatures = new ConcurrentHashMap<>();

    static {
        Set<RomFamily> allRoms = EnumSet.of(RomFamily.MIUI_13, RomFamily.MIUI_14, RomFamily.HYPER_OS_1, RomFamily.HYPER_OS_2, RomFamily.HYPER_OS_3);
        Set<RomFamily> hyperOsOnly = EnumSet.of(RomFamily.HYPER_OS_1, RomFamily.HYPER_OS_2, RomFamily.HYPER_OS_3);

        // 1. Passkey & CredentialManager
        register(new FeatureDescriptor("xgoogle.passkey", "Google Passkey Hybrid Service", "xgoogle",
                AndroidVersionCompat.SDK_UPSIDE_DOWN_CAKE, 36, hyperOsOnly, CompatibilityCategory.B_CODE_ADAPTATION,
                AndroidVersionCompat.supportsCredentialManager() ? FeatureState.ACTIVE : FeatureState.UNSUPPORTED_ON_PLATFORM,
                "Native CredentialManager requires Android 14+; falls back to Autofill on Android 13"));

        // 2. Power Button Assistant Routing
        register(new FeatureDescriptor("xgoogle.power_assistant", "Power Button Assistant Routing", "xgoogle",
                30, 36, allRoms, CompatibilityCategory.B_CODE_ADAPTATION, FeatureState.ACTIVE, null));

        // 3. Navigation Gesture Redirection
        register(new FeatureDescriptor("xgoogle.xiaoai_nav", "XiaoAI Navigation Gesture Redirection", "xgoogle",
                30, 36, allRoms, CompatibilityCategory.A_COMPATIBLE_NATIVE, FeatureState.ACTIVE, null));

        // 4. Circle to Search
        register(new FeatureDescriptor("xgoogle.circle_to_search", "Circle to Search Integration", "xgoogle",
                31, 36, allRoms, CompatibilityCategory.C_ALTERNATIVE_IMPLEMENTATION, FeatureState.FALLBACK_ACTIVE,
                "Operates via SystemUI navigation bar pill hook and Google Lens fallback on API 31-33"));

        // 5. SoundTrigger DSP Keyphrase
        register(new FeatureDescriptor("xgoogle.sound_trigger", "Ok Google DSP Keyphrase Trigger", "xgoogle",
                30, 36, allRoms, CompatibilityCategory.E_HARDWARE_DEPENDENT, FeatureState.ACTIVE,
                "Qualcomm DSP hardware offloading is disabled on HyperOS; software detection used"));

        // 6. FLAG_SECURE Screenshot Bypass
        register(new FeatureDescriptor("xsecurity.flag_secure", "FLAG_SECURE Screenshot Bypass", "xsecurity",
                30, 36, allRoms, CompatibilityCategory.A_COMPATIBLE_NATIVE, FeatureState.ACTIVE, null));

        // 7. CorePatch Signature Bypass
        register(new FeatureDescriptor("xsecurity.core_patch", "CorePatch Signature & Downgrade Bypass", "xsecurity",
                30, 36, allRoms, CompatibilityCategory.A_COMPATIBLE_NATIVE, FeatureState.ACTIVE, null));

        // 8. Refresh Rate in Battery Saver
        register(new FeatureDescriptor("xsecurity.refresh_rate_power_save", "Unlock 90Hz in Battery Saver", "xsecurity",
                30, 36, allRoms, CompatibilityCategory.A_COMPATIBLE_NATIVE, FeatureState.ACTIVE, null));

        // 9. Xiaomi Find Device Geocoder
        register(new FeatureDescriptor("xsecurity.find_device", "Xiaomi Find Device Worldwide Geocoder", "xsecurity",
                30, 36, allRoms, CompatibilityCategory.A_COMPATIBLE_NATIVE, FeatureState.ACTIVE, null));

        // 10. MiLink Cross-Device Notification Relay
        register(new FeatureDescriptor("xnotify.cross_device", "MiLink Cross-Device Notification Relay", "xnotify",
                30, 36, allRoms, CompatibilityCategory.A_COMPATIBLE_NATIVE, FeatureState.ACTIVE, null));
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

    public static String getCompatibilityWarning(String featureId) {
        FeatureDescriptor descriptor = sFeatures.get(featureId);
        return descriptor != null ? descriptor.getWarningMessage() : null;
    }

    public static Map<String, FeatureDescriptor> getAllFeatures() {
        return Collections.unmodifiableMap(sFeatures);
    }

    /** Logs summary of feature capabilities on current runtime. */
    public static void logCapabilityReport() {
        Log.i(TAG, "===== Feature Capability Registry Report =====");
        for (FeatureDescriptor f : sFeatures.values()) {
            Log.i(TAG, String.format("[%s] %s | MinApi: %d | MaxApi: %d | Cat: %s | State: %s | Warning: %s",
                    f.id, f.name, f.minApi, f.maxApi, f.category, f.getState(), f.getWarningMessage()));
        }
        Log.i(TAG, "=============================================");
    }

    private FeatureCapabilityRegistry() {}
}

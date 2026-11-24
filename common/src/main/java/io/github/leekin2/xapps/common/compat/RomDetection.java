package io.github.leekin2.xapps.common.compat;

import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;
import java.lang.reflect.Method;

/**
 * Robust, dynamic detection for Xiaomi ROM generations, Android API levels,
 * hardware codenames, and regional package variants.
 */
public final class RomDetection {
    private static final String TAG = "XApps-RomDetection";

    private static RomFamily sCachedFamily;
    private static String sCachedHyperOsVersion;
    private static String sCachedMiuiVersion;
    private static String sCachedIncremental;
    private static String sCachedRegion;
    private static String sCachedCodename;
    private static Boolean sCachedIsChina;

    /** System property query helper via reflection. */
    public static String getSystemProperty(String key, String defaultValue) {
        try {
            Class<?> sp = Class.forName("android.os.SystemProperties");
            Method get = sp.getMethod("get", String.class, String.class);
            return (String) get.invoke(null, key, defaultValue);
        } catch (Throwable t) {
            return defaultValue;
        }
    }

    /** Returns current Android SDK API level. */
    public static int getAndroidApi() {
        return Build.VERSION.SDK_INT;
    }

    /** Returns true if current hardware is produced by Xiaomi / Redmi / POCO. */
    public static boolean isXiaomiHardware() {
        String manufacturer = Build.MANUFACTURER;
        String brand = Build.BRAND;
        return "Xiaomi".equalsIgnoreCase(manufacturer) || "Redmi".equalsIgnoreCase(manufacturer) || "POCO".equalsIgnoreCase(manufacturer)
                || "Xiaomi".equalsIgnoreCase(brand) || "Redmi".equalsIgnoreCase(brand) || "POCO".equalsIgnoreCase(brand);
    }

    /** Returns the device hardware codename (e.g. thyme, fuxi, ishtar, houji). */
    public static String getDeviceCodename() {
        if (sCachedCodename == null) {
            String prop = getSystemProperty("ro.product.device", "");
            sCachedCodename = !prop.isEmpty() ? prop : Build.DEVICE;
        }
        return sCachedCodename;
    }

    /** Returns the device marketing model (e.g. M2102J2SC). */
    public static String getDeviceModel() {
        return Build.MODEL;
    }

    /** Returns the ROM regional variant (e.g. CN, GLOBAL, EEA, IN, RU). */
    public static String getRegion() {
        if (sCachedRegion == null) {
            sCachedRegion = getSystemProperty("ro.miui.region", "GLOBAL");
        }
        return sCachedRegion;
    }

    /** Returns true if running a China mainland ROM build. */
    public static boolean isChinaRom() {
        if (sCachedIsChina == null) {
            sCachedIsChina = "CN".equalsIgnoreCase(getRegion());
        }
        return sCachedIsChina;
    }

    /** Returns the HyperOS version string if present (e.g. OS1.0.4.0.TGACNXM). */
    public static String getHyperOsVersion() {
        if (sCachedHyperOsVersion == null) {
            sCachedHyperOsVersion = getSystemProperty("ro.mi.os.version.name", "");
        }
        return sCachedHyperOsVersion;
    }

    /** Returns the MIUI UI version string if present (e.g. V140, V130). */
    public static String getMiuiVersion() {
        if (sCachedMiuiVersion == null) {
            sCachedMiuiVersion = getSystemProperty("ro.miui.ui.version.name", "");
        }
        return sCachedMiuiVersion;
    }

    /** Returns the build incremental version string (e.g. V816.0.4.0.TGACNXM). */
    public static String getIncrementalVersion() {
        if (sCachedIncremental == null) {
            sCachedIncremental = getSystemProperty("ro.build.version.incremental", Build.VERSION.INCREMENTAL);
        }
        return sCachedIncremental;
    }

    /**
     * Resolves the active ROM family based on system properties, incremental version,
     * and underlying Android API baseline.
     */
    public static RomFamily getRomFamily() {
        if (sCachedFamily != null) {
            return sCachedFamily;
        }

        String hyperOs = getHyperOsVersion();
        String hyperCode = getSystemProperty("ro.mi.os.version.code", "");
        String miui = getMiuiVersion();
        String miuiCode = getSystemProperty("ro.miui.ui.version.code", "");
        String incremental = getIncrementalVersion();
        int api = getAndroidApi();

        // 1. HyperOS Family Detection
        if (!hyperOs.isEmpty() || !hyperCode.isEmpty()) {
            if (hyperOs.startsWith("OS3.") || "3".equals(hyperCode)) {
                sCachedFamily = RomFamily.HYPER_OS_3;
                return sCachedFamily;
            } else if (hyperOs.startsWith("OS2.") || "2".equals(hyperCode)) {
                sCachedFamily = RomFamily.HYPER_OS_2;
                return sCachedFamily;
            } else if (hyperOs.startsWith("OS1.") || "1".equals(hyperCode) || hyperOs.contains("V816") || incremental.startsWith("V816")) {
                sCachedFamily = RomFamily.HYPER_OS_1;
                return sCachedFamily;
            }
        }

        // Check incremental for HyperOS 1.0 (V816 baseline)
        if (incremental.startsWith("V816.")) {
            sCachedFamily = RomFamily.HYPER_OS_1;
            return sCachedFamily;
        }

        // 2. MIUI Family Detection
        if ("V140".equalsIgnoreCase(miui) || "14".equals(miuiCode) || incremental.startsWith("V14.")) {
            sCachedFamily = RomFamily.MIUI_14;
            return sCachedFamily;
        }
        if ("V130".equalsIgnoreCase(miui) || "13".equals(miuiCode) || incremental.startsWith("V13.")) {
            sCachedFamily = RomFamily.MIUI_13;
            return sCachedFamily;
        }

        // 3. Fallback for Xiaomi hardware without explicit version properties
        if (isXiaomiHardware()) {
            if (api >= 35) {
                sCachedFamily = RomFamily.HYPER_OS_2;
            } else if (api >= 33) {
                sCachedFamily = RomFamily.HYPER_OS_1;
            } else if (api >= 31) {
                sCachedFamily = RomFamily.MIUI_14;
            } else {
                sCachedFamily = RomFamily.MIUI_13;
            }
            return sCachedFamily;
        }

        // 4. Non-Xiaomi device
        sCachedFamily = RomFamily.GENERIC_AOSP;
        return sCachedFamily;
    }

    /**
     * Checks if a specific system or user package is installed and active on the device.
     */
    public static boolean isPackageAvailable(Context context, String packageName) {
        if (context == null || packageName == null) return false;
        try {
            PackageManager pm = context.getPackageManager();
            pm.getPackageInfo(packageName, 0);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Diagnostic logger for debugging multi-ROM detection state.
     */
    public static void logDiagnosticState() {
        Log.i(TAG, "=== Xiaomi Multi-ROM Detection State ===");
        Log.i(TAG, "Device: " + getDeviceCodename() + " (" + getDeviceModel() + ")");
        Log.i(TAG, "Android: " + Build.VERSION.RELEASE + " (API " + getAndroidApi() + ")");
        Log.i(TAG, "Detected ROM Family: " + getRomFamily().getDisplayName());
        Log.i(TAG, "HyperOS Version: " + getHyperOsVersion());
        Log.i(TAG, "MIUI Version: " + getMiuiVersion());
        Log.i(TAG, "Incremental: " + getIncrementalVersion());
        Log.i(TAG, "Region: " + getRegion() + " (isChina: " + isChinaRom() + ")");
        Log.i(TAG, "Fingerprint: " + Build.FINGERPRINT);
        Log.i(TAG, "========================================");
    }

    /** Helper for unit testing to override cached ROM family. */
    public static void setCachedFamilyForTesting(RomFamily family) {
        sCachedFamily = family;
    }

    private RomDetection() {}
}

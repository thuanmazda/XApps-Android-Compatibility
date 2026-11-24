package io.github.leekin2.xapps.common.compat;

import android.os.Build;
import android.util.Log;
import java.lang.reflect.Method;

/**
 * Xiaomi HyperOS and MIUI framework compatibility adapter.
 * Detects ROM generation, device codename, and resolves OEM class structures.
 */
public final class XiaomiFrameworkCompat {
    private static final String TAG = "XApps-XiaomiCompat";

    public static final String CODENAME_THYME = "thyme";
    public static final String MODEL_M2102J2SC = "M2102J2SC";

    private static String sHyperOsVersion;
    private static String sMiuiVersion;
    private static Boolean sIsChinaBuild;
    private static Boolean sIsThyme;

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

    /** Returns true if current device is Xiaomi / Redmi / POCO. */
    public static boolean isXiaomiDevice() {
        return "Xiaomi".equalsIgnoreCase(Build.MANUFACTURER) || "Redmi".equalsIgnoreCase(Build.MANUFACTURER);
    }

    /** Returns true if running Xiaomi HyperOS (1.0 or 2.0+). */
    public static boolean isHyperOs() {
        if (sHyperOsVersion == null) {
            sHyperOsVersion = getSystemProperty("ro.mi.os.version.name", "");
        }
        return !sHyperOsVersion.isEmpty();
    }

    /** Returns true if running Xiaomi HyperOS 1.0 specifically. */
    public static boolean isHyperOs1() {
        if (!isHyperOs()) return false;
        return sHyperOsVersion.startsWith("OS1.") || sHyperOsVersion.contains("V816");
    }

    /** Returns the HyperOS version string (e.g. OS1.0.4.0.TGACNXM). */
    public static String getHyperOsVersion() {
        if (sHyperOsVersion == null) {
            sHyperOsVersion = getSystemProperty("ro.mi.os.version.name", "");
        }
        return sHyperOsVersion;
    }

    /** Returns true if the device is Xiaomi Mi 10S (thyme). */
    public static boolean isMi10S() {
        if (sIsThyme == null) {
            String device = Build.DEVICE;
            String model = Build.MODEL;
            sIsThyme = CODENAME_THYME.equalsIgnoreCase(device)
                    || MODEL_M2102J2SC.equalsIgnoreCase(model)
                    || CODENAME_THYME.equalsIgnoreCase(getSystemProperty("ro.product.device", ""));
        }
        return sIsThyme;
    }

    /** Returns true if running China mainland ROM build. */
    public static boolean isChinaRom() {
        if (sIsChinaBuild == null) {
            String region = getSystemProperty("ro.miui.region", "CN");
            sIsChinaBuild = "CN".equalsIgnoreCase(region);
        }
        return sIsChinaBuild;
    }

    /** Returns the detected ROM family. */
    public static RomFamily getRomFamily() {
        return RomDetection.getRomFamily();
    }

    /**
     * Resolves the single-key policy rule class across MIUI 13, 14, and HyperOS 1, 2, 3.
     */
    public static Class<?> resolvePowerKeyRuleClass(ClassLoader classLoader) {
        String[] adapterCandidates = RomAdapterFactory.getCurrentAdapter().getPowerKeyRuleCandidates();
        String[] fallbackCandidates = new String[]{
                "com.android.server.policy.MiuiSingleKeyRule",
                "com.android.server.policy.singlekeyrule.PowerKeyRule",
                "com.android.server.input.shortcut.singlekeyrule.PowerKeyRule",
                "com.android.server.policy.MiuiPhoneWindowManager"
        };
        for (String candidate : adapterCandidates) {
            try {
                Class<?> cls = Class.forName(candidate, false, classLoader);
                if (cls != null) {
                    Log.d(TAG, "Resolved power key rule class from ROM adapter: " + candidate);
                    return cls;
                }
            } catch (ClassNotFoundException ignored) {}
        }
        for (String candidate : fallbackCandidates) {
            try {
                Class<?> cls = Class.forName(candidate, false, classLoader);
                if (cls != null) {
                    Log.d(TAG, "Resolved power key rule class from fallback: " + candidate);
                    return cls;
                }
            } catch (ClassNotFoundException ignored) {}
        }
        Log.w(TAG, "Failed to resolve power key rule class from candidates");
        return null;
    }

    /** Logs Xiaomi ROM environment diagnostic info. */
    public static void logDiagnosticInfo() {
        Log.i(TAG, "Device: " + Build.DEVICE + " (" + Build.MODEL + ")"
                + ", isMi10S: " + isMi10S()
                + ", isHyperOs: " + isHyperOs() + " (" + getHyperOsVersion() + ")"
                + ", isChinaRom: " + isChinaRom());
    }

    private XiaomiFrameworkCompat() {}
}

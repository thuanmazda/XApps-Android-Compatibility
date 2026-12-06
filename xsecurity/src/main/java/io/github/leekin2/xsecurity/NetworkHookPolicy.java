package io.github.leekin2.xsecurity;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Pure-Java policy and reflection helpers for XSecurity network, IMS, SIM, firewall,
 * and privacy hooks so production code and unit tests share one implementation.
 */
public final class NetworkHookPolicy {
    public static final int SEC_MAIN = 1;
    public static final int SEC_REMOTE = 2;
    public static final int SEC_UI = 4;
    public static final int SEC_POWER_PROC = 8;
    public static final int SEC_BOOT = 16;
    /** SecurityCenter processes hosting SuccessDialogActivity (.bootaware) and SuccessDialogNormalActivity (main). */
    public static final int SIM_DIALOG_PROCESSES = SEC_BOOT | SEC_MAIN;

    public static final String[] SIM_DIALOGS = {
        "com.miui.simlock.activity.SuccessDialogActivity",
        "com.miui.simlock.activity.SuccessDialogNormalActivity"
    };

    private static final Map<String, Boolean> VONR_5G_CARRIER_CONFIG;
    static {
        Map<String, Boolean> map = new LinkedHashMap<>();
        map.put("hide_enabled_5g_bool", Boolean.FALSE);
        map.put("vonr_enabled_bool", Boolean.TRUE);
        map.put("vonr_setting_visibility_bool", Boolean.TRUE);
        map.put("config_is_show_vonr_switch", Boolean.TRUE);
        map.put("config_show_vonr_icon_in_statusbar", Boolean.TRUE);
        VONR_5G_CARRIER_CONFIG = Collections.unmodifiableMap(map);
    }

    private NetworkHookPolicy() { }

    /** Global-ROM VoLTE status bar drawable name for {@code kind}. */
    public static String volteDrawableName(int kind) {
        switch (kind) {
            case 1: return "stat_sys_signal_volte_4g";
            case 2: return "stat_sys_signal_volte_no_frame";
            case 3: return "stat_sys_signal_volte_hd_voice";
            case 4: return "stat_sys_signal_hd_big";
            case 5: return "stat_sys_signal_volte_vo4g";
            default: return "stat_sys_signal_volte";
        }
    }

    /** Global-ROM VoNR status bar drawable name for {@code kind}. */
    public static String vonrDrawableName(int kind) {
        return kind == 1 || kind == 2 ? "stat_sys_signal_vonr_no_frame" : "stat_sys_signal_vonr";
    }

    /** Resolves HyperOS 1.0 drawable kind from base (-1 sentinel) and per-slot carrier resources. */
    public static int resolveLegacyVolteType(int customType, int slotType) {
        int kind = customType == -1 ? slotType : customType;
        return kind < 0 ? 0 : kind;
    }

    /** Exact global-ROM StatusBarMobileView VoLTE visibility logic. */
    public static boolean legacyVolteVisible(boolean volte, boolean hideVolte, boolean dripEnd,
            boolean wifiAvailable, boolean showVolteWhenWifiOnAndDripEnd) {
        if (dripEnd && wifiAvailable && !showVolteWhenWifiOnAndDripEnd) return false;
        return volte && !hideVolte;
    }

    /** Read-only map of CarrierConfig boolean overrides applied for 5G/VoNR visibility. */
    public static Map<String, Boolean> vonr5gCarrierConfigDefaults() {
        return VONR_5G_CARRIER_CONFIG;
    }

    /** Mirrors FiveGUtils.isVonrSwitchVisiable: carrier config never bypasses SA/VoNR hardware support. */
    public static boolean isVonrMenuVisible(boolean saSlotSupported, boolean hardwareVoNrSupported,
            boolean configShowVonrSwitch, boolean secretCodeOverride) {
        if (!saSlotSupported) return false;
        return secretCodeOverride || (hardwareVoNrSupported && configShowVonrSwitch);
    }

    /** Finds a declared method walking {@code leaf}'s superclasses while package matches {@code pkgPrefix}. */
    public static Method findDeclaredMethodInHierarchy(Class<?> leaf, String pkgPrefix,
            String methodName, Class<?>... parameterTypes) {
        for (Class<?> type = leaf; type != null && type.getName().startsWith(pkgPrefix); type = type.getSuperclass()) {
            try {
                return type.getDeclaredMethod(methodName, parameterTypes);
            } catch (NoSuchMethodException inherited) {
                // Continue up the app hierarchy (never crossing into framework classes).
            }
        }
        return null;
    }

    /** Exposes only user-0 non-platform UIDs [10000, 100000) not protected by Xiaomi's presets. */
    public static boolean isEligibleFirewallApp(int uid, String pkg,
            boolean protectedFirewall, boolean protectedBackground) {
        if (pkg == null || pkg.isEmpty()) return false;
        if (uid < 10000 || uid >= 100000) return false;
        return !protectedFirewall && !protectedBackground;
    }

    /** True when an optional privacy target is safely absent/merged because its primary target succeeded. */
    public static boolean isExpectedOptionalPrivacyGap(String targetName, int matchCount, boolean primaryHooked) {
        if (matchCount != 0 || !primaryHooked) return false;
        return "op_http".equals(targetName) || "ad_first_active".equals(targetName);
    }

    /** Formats the non-hooked log message, reporting real misses unless the primary target covers the gap. */
    public static String formatPrivacyMissMessage(String targetName, int matchCount,
            boolean primaryHooked, String optionalNote) {
        if (optionalNote != null && isExpectedOptionalPrivacyGap(targetName, matchCount, primaryHooked)) {
            return optionalNote;
        }
        return "privacy: " + targetName + " not unique (" + matchCount + "), left alone";
    }

    /** Extracts the Android resource entry name from a resource or theme path (e.g. ".9.png", ".png", ".xml"). */
    public static String extractResourceEntryName(CharSequence path) {
        if (path == null || path.length() == 0) return null;
        String s = path.toString();
        int slash = s.lastIndexOf('/');
        String file = slash >= 0 ? s.substring(slash + 1) : s;
        int dot = file.indexOf('.');
        String entry = dot >= 0 ? file.substring(0, dot) : file;
        return entry.isEmpty() ? null : entry;
    }

    /** True if {@code entryName} is a SystemUI mobile signal bar or 4G/5G/data-type drawable to keep stock HyperOS. */
    public static boolean isStockSignalOrDataDrawable(String entryName) {
        if (entryName == null || entryName.isEmpty()) return false;
        String n = entryName.toLowerCase(Locale.ROOT);
        if (n.contains("wifi") || n.contains("hotspot") || n.contains("bluetooth")
                || n.contains("flightmode") || n.contains("airplane") || n.contains("battery")
                || n.contains("volte") || n.contains("vonr") || n.contains("vowifi")
                || n.contains("data_saver") || n.contains("roam") || n.contains("signal_hd")) {
            return false;
        }
        if (n.startsWith("stat_sys_signal_")) {
            String suffix = n.substring("stat_sys_signal_".length());
            if (suffix.isEmpty()) return false;
            char first = suffix.charAt(0);
            if (first >= '0' && first <= '5') return true;
            return suffix.startsWith("null")
                    || suffix.startsWith("in_left") || suffix.startsWith("out_left")
                    || suffix.startsWith("inout_left") || suffix.startsWith("data_left")
                    || suffix.startsWith("in_right") || suffix.startsWith("out_right")
                    || suffix.startsWith("inout_right") || suffix.startsWith("data_right")
                    || suffix.startsWith("single_") || suffix.startsWith("dual_")
                    || suffix.startsWith("no_sim") || suffix.startsWith("not_connected")
                    || suffix.startsWith("level_")
                    || suffix.startsWith("4g") || suffix.startsWith("5g")
                    || suffix.startsWith("lte") || suffix.startsWith("3g") || suffix.startsWith("2g");
        }
        return n.equals("signal_5g") || n.startsWith("signal_5g_")
                || n.equals("signal_4g") || n.startsWith("signal_4g_")
                || n.startsWith("signal_lte_")
                || n.startsWith("stat_sys_5g") || n.startsWith("stat_sys_4g") || n.startsWith("stat_sys_lte")
                || n.startsWith("ic_4g_") || n.startsWith("ic_5g_") || n.startsWith("ic_lte_")
                || n.startsWith("ic_3g_") || n.startsWith("ic_2g_") || n.startsWith("ic_h_plus_")
                || n.startsWith("ic_h_mobiledata") || n.startsWith("ic_e_mobiledata")
                || n.startsWith("ic_g_mobiledata")
                || n.startsWith("stat_sys_data_connected_");
    }

    /** True if {@code entryName} is a SystemUI theme value controlling status bar signal size or 4G/5G layout. */
    public static boolean isStockSignalOrDataThemeValue(String entryName) {
        if (entryName == null || entryName.isEmpty()) return false;
        String n = entryName.toLowerCase(Locale.ROOT);
        return "statusbar_signal_size".equals(n)
                || "config_show_data_type_left_single".equals(n)
                || n.startsWith("status_bar_mobile_signal_")
                || n.startsWith("status_bar_mobile_type_")
                || n.startsWith("mobile_signal_");
    }
}

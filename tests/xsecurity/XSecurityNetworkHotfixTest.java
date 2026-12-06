package io.github.leekin2.xsecurity.test;

import io.github.leekin2.xsecurity.NetworkHookPolicy;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

/**
 * Regression test suite for HyperOS 1.0 (API 33) XSecurity network hotfixes.
 * Covers pure policy logic in NetworkHookPolicy and verifies verified DEX hook
 * signatures across ImsIconHooks, PhoneHooks, SecurityHooks, NetworkControlHooks,
 * PrivacyHooks, XSecurityModule, and MainActivity/UI texts.
 */
public class XSecurityNetworkHotfixTest {

    public static void main(String[] args) throws Exception {
        System.out.println("Starting XSecurity Network Hotfix Regression Tests...");

        testImsLegacyDrawablesAndVisibility();
        testPhoneVoNrCarrierConfigAndHardwareGating();
        testSimSuccessDialogHierarchyAndRouting();
        testNetworkControlEligibilityPolicy();
        testPrivacyOptionalGapClassification();
        testStockSignalAndDataThemePolicy();
        testVerifiedSourceHooksAndUiFixes();

        System.out.println("ALL XSECURITY NETWORK HOTFIX TESTS PASSED (7/7 suites).");
    }

    private static void testImsLegacyDrawablesAndVisibility() {
        assertEq("stat_sys_signal_volte", NetworkHookPolicy.volteDrawableName(0), "default volte");
        assertEq("stat_sys_signal_volte_4g", NetworkHookPolicy.volteDrawableName(1), "volte 4g");
        assertEq("stat_sys_signal_volte_no_frame", NetworkHookPolicy.volteDrawableName(2), "volte no frame");
        assertEq("stat_sys_signal_volte_hd_voice", NetworkHookPolicy.volteDrawableName(3), "volte hd voice");
        assertEq("stat_sys_signal_hd_big", NetworkHookPolicy.volteDrawableName(4), "volte hd big");
        assertEq("stat_sys_signal_volte_vo4g", NetworkHookPolicy.volteDrawableName(5), "volte vo4g");
        assertEq("stat_sys_signal_volte", NetworkHookPolicy.volteDrawableName(99), "fallback volte");

        assertEq("stat_sys_signal_vonr", NetworkHookPolicy.vonrDrawableName(0), "default vonr");
        assertEq("stat_sys_signal_vonr_no_frame", NetworkHookPolicy.vonrDrawableName(1), "vonr no frame 1");
        assertEq("stat_sys_signal_vonr_no_frame", NetworkHookPolicy.vonrDrawableName(2), "vonr no frame 2");
        assertEq("stat_sys_signal_vonr", NetworkHookPolicy.vonrDrawableName(3), "vonr framed 3");

        assertEq(3, NetworkHookPolicy.resolveLegacyVolteType(3, 1), "custom takes precedence");
        assertEq(2, NetworkHookPolicy.resolveLegacyVolteType(-1, 2), "-1 falls back to slot");
        assertEq(0, NetworkHookPolicy.resolveLegacyVolteType(-1, -1), "both -1 default to 0");
        assertEq(0, NetworkHookPolicy.resolveLegacyVolteType(-5, 2), "negative custom clamps to 0");

        // Global StatusBarMobileView visibility: visible when volte && !hideVolte (even with wifiAvailable unless dripEnd hides it).
        assertTrue(NetworkHookPolicy.legacyVolteVisible(true, false, false, true, false), "volte visible with wifi when not drip-end");
        assertTrue(!NetworkHookPolicy.legacyVolteVisible(true, true, false, false, false), "hideVolte suppresses icon");
        assertTrue(!NetworkHookPolicy.legacyVolteVisible(false, false, false, false, false), "unregistered volte stays hidden");
        assertTrue(!NetworkHookPolicy.legacyVolteVisible(true, false, true, true, false), "drip-end + wifi hides when flag false");
        assertTrue(NetworkHookPolicy.legacyVolteVisible(true, false, true, true, true), "drip-end + wifi shows when carrier flag true");
    }

    private static void testPhoneVoNrCarrierConfigAndHardwareGating() {
        Map<String, Boolean> cfg = NetworkHookPolicy.vonr5gCarrierConfigDefaults();
        assertEq(Boolean.FALSE, cfg.get("hide_enabled_5g_bool"), "5G switch unhidden");
        assertEq(Boolean.TRUE, cfg.get("vonr_enabled_bool"), "vonr_enabled_bool");
        assertEq(Boolean.TRUE, cfg.get("vonr_setting_visibility_bool"), "vonr_setting_visibility_bool");
        assertEq(Boolean.TRUE, cfg.get("config_is_show_vonr_switch"), "config_is_show_vonr_switch");
        assertEq(Boolean.TRUE, cfg.get("config_show_vonr_icon_in_statusbar"), "config_show_vonr_icon_in_statusbar");

        // FiveGUtils.isVonrSwitchVisiable preserves hardware SA + VoNR checks (never fabricated on unsupported hardware).
        assertTrue(!NetworkHookPolicy.isVonrMenuVisible(false, true, true, false), "non-SA slot must not show VoNR");
        assertTrue(!NetworkHookPolicy.isVonrMenuVisible(true, false, true, false), "unsupported VoNR modem must stay hidden");
        assertTrue(NetworkHookPolicy.isVonrMenuVisible(true, true, true, false), "SA + VoNR hw + carrier config shows menu");
        assertTrue(NetworkHookPolicy.isVonrMenuVisible(true, false, false, true), "SA + secret code override");
    }

    static class MockFrameworkActivity {
        protected void onCreate(Object bundle) { }
    }

    static class MockSimSuccessBase extends MockFrameworkActivity {
        @Override
        protected void onCreate(Object bundle) { }
    }

    static class MockSimSuccessNormal extends MockSimSuccessBase {
    }

    static class MockForeignActivity extends MockFrameworkActivity {
    }

    private static void testSimSuccessDialogHierarchyAndRouting() throws Exception {
        assertEq(NetworkHookPolicy.SEC_BOOT | NetworkHookPolicy.SEC_MAIN,
                NetworkHookPolicy.SIM_DIALOG_PROCESSES, "SIM dialog hosts BOOT | MAIN");
        assertEq(2, NetworkHookPolicy.SIM_DIALOGS.length, "both SuccessDialog activities covered");

        String testPkgPrefix = XSecurityNetworkHotfixTest.class.getName() + "$MockSim";
        Method direct = NetworkHookPolicy.findDeclaredMethodInHierarchy(
                MockSimSuccessBase.class, testPkgPrefix, "onCreate", Object.class);
        assertTrue(direct != null && direct.getDeclaringClass() == MockSimSuccessBase.class,
                "direct SuccessDialogActivity.onCreate resolved");

        Method inherited = NetworkHookPolicy.findDeclaredMethodInHierarchy(
                MockSimSuccessNormal.class, testPkgPrefix, "onCreate", Object.class);
        assertTrue(inherited != null && inherited.getDeclaringClass() == MockSimSuccessBase.class,
                "inherited SuccessDialogNormalActivity resolves parent onCreate");

        Method frameworkOnly = NetworkHookPolicy.findDeclaredMethodInHierarchy(
                MockForeignActivity.class, XSecurityNetworkHotfixTest.class.getName() + "$MockForeign",
                "onCreate", Object.class);
        assertTrue(frameworkOnly == null, "must never walk into framework Activity.onCreate");
    }

    private static void testNetworkControlEligibilityPolicy() {
        assertTrue(NetworkHookPolicy.isEligibleFirewallApp(10123, "com.miui.gallery", false, false),
                "user-0 system app eligible");
        assertTrue(!NetworkHookPolicy.isEligibleFirewallApp(1000, "android", false, false),
                "system UID 1000 excluded");
        assertTrue(!NetworkHookPolicy.isEligibleFirewallApp(1001, "com.android.phone", false, false),
                "radio UID 1001 excluded");
        assertTrue(!NetworkHookPolicy.isEligibleFirewallApp(99910123, "com.whatsapp", false, false),
                "dual-app / clone UID >= 100000 excluded");
        assertTrue(!NetworkHookPolicy.isEligibleFirewallApp(10123, "", false, false),
                "empty package excluded");
        assertTrue(!NetworkHookPolicy.isEligibleFirewallApp(10123, null, false, false),
                "null package excluded");
        assertTrue(!NetworkHookPolicy.isEligibleFirewallApp(10123, "com.miui.core", true, false),
                "firewall whitelist protected");
        assertTrue(!NetworkHookPolicy.isEligibleFirewallApp(10123, "com.miui.core", false, true),
                "background policy protected");
    }

    private static void testPrivacyOptionalGapClassification() {
        assertTrue(NetworkHookPolicy.isExpectedOptionalPrivacyGap("op_http", 0, true),
                "op_http merged into op_https on API 33");
        assertTrue(NetworkHookPolicy.isExpectedOptionalPrivacyGap("ad_first_active", 0, true),
                "ad_first_active absent in API 33 MSA");
        assertTrue(!NetworkHookPolicy.isExpectedOptionalPrivacyGap("op_http", 0, false),
                "not expected if primary hook failed");
        assertTrue(!NetworkHookPolicy.isExpectedOptionalPrivacyGap("op_http", 2, true),
                "multiple matches remain ambiguous");
        assertTrue(!NetworkHookPolicy.isExpectedOptionalPrivacyGap("op_https", 0, true),
                "primary op_https missing must still report");

        assertEq("privacy: op_http merged into op_https on this build",
                NetworkHookPolicy.formatPrivacyMissMessage("op_http", 0, true,
                        "privacy: op_http merged into op_https on this build"),
                "logs merged note when op_https hooked");
        assertEq("privacy: op_http not unique (0), left alone",
                NetworkHookPolicy.formatPrivacyMissMessage("op_http", 0, false,
                        "privacy: op_http merged into op_https on this build"),
                "does NOT swallow miss when primary op_https failed");
        assertEq("privacy: ad_first_active not unique (0), left alone",
                NetworkHookPolicy.formatPrivacyMissMessage("ad_first_active", 0, false,
                        "privacy: ad_first_active absent in this MSA build"),
                "does NOT swallow miss when primary ad_last_used failed");
        assertEq("privacy: op_http not unique (2), left alone",
                NetworkHookPolicy.formatPrivacyMissMessage("op_http", 2, true,
                        "privacy: op_http merged into op_https on this build"),
                "ambiguous match still logs not unique");
    }

    private static void testStockSignalAndDataThemePolicy() {
        assertEq("stat_sys_signal_4_darkmode",
                NetworkHookPolicy.extractResourceEntryName("nightmode/res/drawable-xxhdpi/stat_sys_signal_4_darkmode.png"),
                "extract png entry name");
        assertEq("ic_5g_uc_mobiledata",
                NetworkHookPolicy.extractResourceEntryName("res/drawable/ic_5g_uc_mobiledata.xml"),
                "extract xml entry name");
        assertEq("panel_bg",
                NetworkHookPolicy.extractResourceEntryName("res/drawable-xxhdpi/panel_bg.9.png"),
                "extract 9-patch entry name");
        assertTrue(NetworkHookPolicy.extractResourceEntryName(null) == null, "null path");
        assertTrue(NetworkHookPolicy.extractResourceEntryName("") == null, "empty path");

        // Positive: stock HyperOS signal bars & 4G/5G/data icons
        String[] positives = {
            "stat_sys_signal_0", "stat_sys_signal_4_darkmode", "stat_sys_signal_5_no_voice_tint",
            "stat_sys_signal_null", "stat_sys_signal_inout_left_tint",
            "signal_5g_on", "signal_5g_off_darkmode",
            "ic_4g_mobiledata", "ic_5g_uc_mobiledata",
            "stat_sys_data_connected_4g", "stat_sys_data_connected_5g"
        };
        for (String name : positives) {
            assertTrue(NetworkHookPolicy.isStockSignalOrDataDrawable(name), "expected stock signal/data match: " + name);
        }

        // Negative: other theme drawables & VoLTE/VoNR/WiFi/BT/battery must keep applied theme
        String[] negatives = {
            "stat_sys_wifi_signal_4", "stat_sys_slave_wifi_signal_2", "stat_sys_hotspot_signal_3",
            "stat_sys_data_bluetooth_connected", "stat_sys_data_saver", "stat_sys_signal_flightmode",
            "stat_sys_signal_volte", "stat_sys_signal_volte_4g", "stat_sys_signal_vonr",
            "stat_sys_signal_hd_big", "stat_sys_data_connected_roam", "battery_meter_bg"
        };
        for (String name : negatives) {
            assertTrue(!NetworkHookPolicy.isStockSignalOrDataDrawable(name), "must preserve theme drawable: " + name);
        }

        assertTrue(NetworkHookPolicy.isStockSignalOrDataThemeValue("statusbar_signal_size"), "statusbar_signal_size");
        assertTrue(NetworkHookPolicy.isStockSignalOrDataThemeValue("config_show_data_type_left_single"), "config_show_data_type_left_single");
        assertTrue(NetworkHookPolicy.isStockSignalOrDataThemeValue("status_bar_mobile_signal_width"), "status_bar_mobile_signal_width");
        assertTrue(!NetworkHookPolicy.isStockSignalOrDataThemeValue("dark_mode_icon_color_single_tone"), "dark_mode_icon_color_single_tone");
        assertTrue(!NetworkHookPolicy.isStockSignalOrDataThemeValue("notification_bg_color"), "notification_bg_color");
        assertTrue(!NetworkHookPolicy.isStockSignalOrDataThemeValue("qs_control_header_clock_color"), "qs_control_header_clock_color");
    }

    private static void testVerifiedSourceHooksAndUiFixes() throws IOException {
        Path root = Paths.get(".");
        String ims = read(root.resolve("xsecurity/src/main/java/io/github/leekin2/xsecurity/ImsIconHooks.java"));
        assertContains(ims, "getStatusBarVolteType", "preserves HyperOS 2-4 drawable path");
        assertContains(ims, "MiuiMobileIconBinder$bind$1$1$10", "preserves HyperOS 2-4 visibility path");
        assertContains(ims, "getVolteResId", "API 33 policy getVolteResId");
        assertContains(ims, "getVonrResId", "API 33 policy getVonrResId");
        assertContains(ims, "transformVolteDrawableId", "API 33 transformVolteDrawableId");
        assertContains(ims, "transformVonrDrawableId", "API 33 transformVonrDrawableId");
        assertContains(ims, "MiuiStatusBarSignalPolicy", "API 33 signal policy showNewHD clear");
        assertContains(ims, "StatusBarMobileView", "API 33 mobile view visibility fix");
        assertContains(ims, "HDController", "API 33 dual-SIM combined hd slot suppression");
        assertContains(ims, "ControlCenter", "Global ROM DATA_USAGE ControlCenter helper");

        String phone = read(root.resolve("xsecurity/src/main/java/io/github/leekin2/xsecurity/PhoneHooks.java"));
        assertContains(phone, "supportSecretCodeForVolteAndWfc", "secret code bypass");
        assertContains(phone, "hideVolteOptionForOperatorCustimized", "operator VoLTE hide bypass");
        assertContains(phone, "updateVoLTECarrierConfig", "carrier config override hook");

        String sec = read(root.resolve("xsecurity/src/main/java/io/github/leekin2/xsecurity/SecurityHooks.java"));
        assertContains(sec, "SIM_DIALOG_PROCESSES", "simSuccessDialog BOOT | MAIN gate");
        assertContains(sec, "simDialogOnCreate", "simSuccessDialog hierarchy lookup");

        String module = read(root.resolve("xsecurity/src/main/java/io/github/leekin2/xsecurity/XSecurityModule.java"));
        assertContains(module, "installDataUsageHelper", "SystemUI ControlCenter DATA_USAGE helper wired");

        String main = read(root.resolve("xsecurity/src/main/kotlin/io/github/leekin2/xsecurity/MainActivity.kt"));
        assertContains(main, "parasiticLsposedHint", "parasitic LSPosed handling in openLsposed");
        assertContains(main, "com.android.systemui", "restartApps includes SystemUI");
        assertContains(main, "com.android.phone", "restartApps includes Phone");
        assertContains(main, "texts.restartHint", "restart hint toast on switch toggle");

        String privacy = read(root.resolve("xsecurity/src/main/java/io/github/leekin2/xsecurity/PrivacyHooks.java"));
        assertContains(privacy, "answerOptional", "uses answerOptional with explicit primaryHooked flag");
        assertContains(privacy, "httpsHooked, \"privacy: op_http merged", "passes httpsHooked to op_http");
        assertContains(privacy, "lastUsedHooked, \"privacy: ad_first_active absent", "passes lastUsedHooked to ad_first_active");
        assertContains(privacy, "NetworkHookPolicy.formatPrivacyMissMessage", "formats miss via shared policy");
        assertTrue(!privacy.contains("isExpectedOptionalPrivacyGap(name, found.size(), true)"),
                "must never hardcode primaryHooked=true in answer");
    }

    private static String read(Path path) throws IOException {
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private static void assertContains(String text, String needle, String msg) {
        if (!text.contains(needle)) throw new AssertionError("Missing '" + needle + "': " + msg);
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) throw new AssertionError("Assertion failed: " + msg);
    }

    private static void assertEq(Object expected, Object actual, String msg) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(msg + " — expected=" + expected + ", actual=" + actual);
        }
    }
}

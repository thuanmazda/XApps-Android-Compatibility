package io.github.leekin2.xgoogle;

import android.content.Context;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import static io.github.leekin2.xgoogle.RootShell.run;

/** Root is used only after the user asks to check/install the companion. */
public final class CompanionInstaller {
    /** XGoogle's system parts live in the XApps root module (once the separate xgoogle_companion). */
    private static final String DIR="/data/adb/modules/xapps";
    private static final String UPDATE_DIR="/data/adb/modules_update/xapps";
    /** The module packed into the APK: the XApps module without the app itself. */
    private static final String ASSET="xapps-module.zip";
    /** Separate companion modules; an installed one is reported as out of date so XApps replaces it. */
    private static final String OLD_DIRS="/data/adb/modules/xgoogle_companion /data/adb/modules/coogle_companion";
    /**
     * A file only the module puts on the system, looked up in init's mount view: newer KernelSU
     * builds mount module files only through a mount metamodule, and without one nothing shows up.
     */
    private static final String MOUNTED="/proc/1/root/product/etc/permissions/xgoogle-hyperos.xml";
    /**
     * MISSING, DISABLED, PENDING, READY, OUTDATED when the installed one is older than the bundled
     * one, or NOT_MOUNTED when it is installed but its files are not on the system.
     */
    public static String check(Context context) throws Exception {
        String output = run("d="+DIR+"; u="+UPDATE_DIR+"; old=MISSING; "
                +"for o in "+OLD_DIRS+"; do [ -f \"$o/module.prop\" ] && [ ! -f \"$o/remove\" ] && old=OLD; done; "
                +"if [ -f \"$u/module.prop\" ]; then "
                +"if [ -f \"$u/disable\" ] || [ -f \"$u/remove\" ]; then echo DISABLED; else echo PENDING; fi; "
                +"elif [ ! -f \"$d/module.prop\" ]; then echo $old; "
                +"elif [ -f \"$d/disable\" ] || [ -f \"$d/remove\" ]; then echo DISABLED; "
                +"else echo \"READY $(sed -n 's/^versionCode=//p' \"$d/module.prop\") $([ -f "+MOUNTED+" ] && echo mounted)\"; fi",20).trim();
        String[] last = output.substring(output.lastIndexOf('\n') + 1).trim().split(" ");
        String state = last[0];
        if ("OLD".equals(state)) return "OUTDATED";
        if (!java.util.Set.of("MISSING", "DISABLED", "PENDING", "READY").contains(state))
            throw new java.io.IOException("Companion module state unreadable");
        if ("READY".equals(state) && last.length > 1) {
            try { if (Integer.parseInt(last[1].trim()) < bundledVersion(context)) return "OUTDATED"; }
            catch (NumberFormatException unreadable) { /* an unreadable version is not reported as outdated */ }
            if (last.length < 3) return "NOT_MOUNTED";
        }
        return state;
    }
    /** versionCode of the companion module packed into the APK. */
    static int bundledVersion(Context context) throws java.io.IOException {
        try (java.util.zip.ZipInputStream zip = new java.util.zip.ZipInputStream(context.getAssets().open(ASSET))) {
            for (java.util.zip.ZipEntry entry; (entry = zip.getNextEntry()) != null; ) {
                if (!"module.prop".equals(entry.getName())) continue;
                for (String line : new String(zip.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).split("\n"))
                    if (line.startsWith("versionCode=")) return Integer.parseInt(line.substring(12).trim());
            }
        }
        throw new java.io.IOException("Bundled companion version missing");
    }
    static String moduleInstallCommand(String quotedZip) {
        // Check active root manager via su -v before probing paths so stale leftover binaries
        // (e.g. an inactive ksud on an APatch device) do not hijack module installation.
        return "install_mod() { "
                + "su_ver=$(su -v 2>/dev/null || true); "
                + "case \"$su_ver\" in "
                + "*APatch*|*FolkPatch*) "
                + "if [ -x /data/adb/apd ]; then /data/adb/apd module install \"$1\"; return $?; fi; "
                + "if command -v apd >/dev/null 2>&1; then apd module install \"$1\"; return $?; fi ;; "
                + "*KernelSU*|*KSU*|*SukiSU*) "
                + "if [ -x /data/adb/ksu/bin/ksud ]; then /data/adb/ksu/bin/ksud module install \"$1\"; return $?; fi; "
                + "if [ -x /data/adb/ksud ]; then /data/adb/ksud module install \"$1\"; return $?; fi; "
                + "if command -v ksud >/dev/null 2>&1; then ksud module install \"$1\"; return $?; fi ;; "
                + "*MAGISK*|*Magisk*) "
                + "if command -v magisk >/dev/null 2>&1; then magisk --install-module \"$1\"; return $?; fi ;; "
                + "esac; "
                + "if [ -x /data/adb/ksu/bin/ksud ]; then /data/adb/ksu/bin/ksud module install \"$1\"; "
                + "elif [ -x /data/adb/ksud ]; then /data/adb/ksud module install \"$1\"; "
                + "elif [ -x /data/adb/apd ]; then /data/adb/apd module install \"$1\"; "
                + "else magisk --install-module \"$1\"; fi; "
                + "}; install_mod " + quotedZip;
    }

    public static void install(Context context) throws Exception {
        Path zip=context.getCacheDir().toPath().resolve(ASSET);
        try (InputStream source=context.getAssets().open(ASSET)) { Files.copy(source,zip,java.nio.file.StandardCopyOption.REPLACE_EXISTING); }
        String quoted="'"+zip.toString().replace("'","'\\''")+"'";
        run(moduleInstallCommand(quoted),120);
        // Grant the Google apps their permissions now rather than at the next boot. The module
        // waits in modules_update until then; a failure here must not fail the install.
        try {
            run("for d in "+UPDATE_DIR+" "+DIR+"; do "
                    +"[ -f \"$d/grant-google.sh\" ] && { /system/bin/sh \"$d/grant-google.sh\"; break; }; done",180);
        } catch (Exception failure) {
            android.util.Log.w("XGoogle", "Google permissions are granted at the next boot instead", failure);
        }
    }
    /**
     * HyperOS: point the native double-press-power function at the default wallet
     * (launch_QAW_wallet), remembering the previous choice so turning it off restores it.
     */
    static String walletPowerCommand(boolean enabled) {
        String saved = "/data/adb/xgoogle_double_click_power_key";
        String key = WalletPowerPolicy.HYPEROS_DOUBLE_CLICK_SETTING;
        String action = WalletPowerPolicy.HYPEROS_ACTION;
        if (enabled) {
            return "cur=$(settings get system " + key + "); "
                    + "[ \"$cur\" = " + action + " ] || echo \"$cur\" > " + saved + " && "
                    + "settings put system " + key + " " + action;
        }
        // Only restore the backup if double_click_power_key still holds launch_QAW_wallet
        // (matching module/uninstall.sh), so a later manual choice by the user is preserved.
        return "cur=$(settings get system " + key + "); "
                + "if [ \"$cur\" = " + action + " ]; then "
                + "prev=$(cat " + saved + " 2>/dev/null); [ -n \"$prev\" ] && [ \"$prev\" != null ] || prev=none; "
                + "settings put system " + key + " \"$prev\" && rm -f " + saved + "; "
                + "else rm -f " + saved + "; fi";
    }

    public static void applyHyperOsWalletPower(boolean enabled) throws Exception {
        run(walletPowerCommand(enabled), 20);
    }
    /**
     * HyperOS: the companion routes the nav-handle long press to Google on every boot. While
     * Circle to Search is off, leave a marker so it stops, and put the user's own choice back.
     */
    public static void applyHyperOsNavigationKey(boolean enabled) throws Exception {
        String backup="/data/adb/xgoogle_keys_backup", off="/data/adb/xgoogle_nav_off";
        if (enabled) run("rm -f "+off+" && if [ -f "+backup+" ]; then "
                +"settings put system long_press_home_key launch_google_search; fi",20);
        else run("touch "+off+" && if [ -f "+backup+" ] && "
                +"[ \"$(settings get system long_press_home_key)\" = launch_google_search ]; then "
                +"home=$(sed -n 's/^home=//p' "+backup+"); "
                +"if [ -z \"$home\" ] || [ \"$home\" = null ]; then settings delete system long_press_home_key; "
                +"else settings put system long_press_home_key \"$home\"; fi; fi",20);
    }
    /**
     * HyperOS: the companion routes the power-key long press to Google on every boot. While the
     * power switch is off, leave a marker so it stops, and put the user's own choice (XiaoAi) back.
     */
    public static void applyHyperOsPowerKey(boolean enabled) throws Exception {
        String backup="/data/adb/xgoogle_keys_backup", off="/data/adb/xgoogle_power_off";
        if (enabled) run("rm -f "+off+" && if [ -f "+backup+" ]; then "
                +"settings put system long_press_power_key launch_google_search; fi",20);
        else run("touch "+off+" && if [ \"$(settings get system long_press_power_key)\" = launch_google_search ]; then "
                +"power=$(sed -n 's/^power=//p' "+backup+" 2>/dev/null); "
                +"if [ -z \"$power\" ] || [ \"$power\" = null ]; then power=launch_voice_assistant; fi; "
                +"settings put system long_press_power_key \"$power\"; fi",20);
    }
    private CompanionInstaller() {}
}

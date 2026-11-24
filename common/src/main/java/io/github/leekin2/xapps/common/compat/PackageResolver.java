package io.github.leekin2.xapps.common.compat;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.ActivityInfo;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

/**
 * Android 13+ compliant package and component resolution utility.
 * Adheres to package visibility constraints and provides resilient package queries.
 */
public final class PackageResolver {
    private static final String TAG = "XApps-PackageResolver";

    /* Core Google Packages */
    public static final String PKG_GOOGLE_SEARCH = "com.google.android.googlequicksearchbox";
    public static final String PKG_GMS = "com.google.android.gms";
    public static final String PKG_WALLET = "com.google.android.apps.walletnfcrel";
    public static final String PKG_PHOTOS = "com.google.android.apps.photos";

    /* Core Xiaomi Framework Packages */
    public static final String PKG_SYSTEMUI = "com.android.systemui";
    public static final String PKG_SETTINGS = "com.android.settings";
    public static final String PKG_SECURITY_CENTER = "com.miui.securitycenter";
    public static final String PKG_FIND_DEVICE = "com.xiaomi.finddevice";
    public static final String PKG_VOICE_ASSIST = "com.miui.voiceassist";
    public static final String PKG_MILINK = "com.milink.service";
    public static final String PKG_THEME_MANAGER = "com.android.thememanager";
    public static final String PKG_UPDATER = "com.android.updater";
    public static final String PKG_JOYOSE = "com.xiaomi.joyose";
    public static final String PKG_POWER_KEEPER = "com.miui.powerkeeper";
    public static final String PKG_CAMERA = "com.android.camera";

    /** Safely checks if a package is installed. */
    public static boolean isPackageInstalled(PackageManager pm, String packageName) {
        if (pm == null || packageName == null) return false;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0));
            } else {
                pm.getPackageInfo(packageName, 0);
            }
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        } catch (Throwable t) {
            Log.w(TAG, "Error checking package installation: " + packageName, t);
            return false;
        }
    }

    /** Safely checks if a package is a system app. */
    public static boolean isSystemApp(PackageManager pm, String packageName) {
        if (pm == null || packageName == null) return false;
        try {
            ApplicationInfo info;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                info = pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0));
            } else {
                info = pm.getApplicationInfo(packageName, 0);
            }
            return (info.flags & (ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Safely checks if a specific component is enabled and usable. */
    public static boolean isComponentUsable(PackageManager pm, ComponentName component) {
        if (pm == null || component == null) return false;
        try {
            ActivityInfo info;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                info = pm.getActivityInfo(component, PackageManager.ComponentInfoFlags.of(PackageManager.MATCH_SYSTEM_ONLY));
            } else {
                info = pm.getActivityInfo(component, PackageManager.MATCH_SYSTEM_ONLY);
            }
            int state = pm.getComponentEnabledSetting(component);
            boolean enabled = state == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    || (state != PackageManager.COMPONENT_ENABLED_STATE_DISABLED && info.enabled);
            return enabled && info.exported;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        } catch (Throwable t) {
            return false;
        }
    }

    private PackageResolver() {}
}

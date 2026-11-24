package io.github.leekin2.xapps.common.compat;

import android.os.Build;

/**
 * Compatibility adapter for Xiaomi HyperOS 3.0 (Android 15 - 16 / API 35 - 36).
 * Dynamically queries underlying Android base (API 35 vs API 36) without assumptions.
 */
public final class HyperOs3Adapter implements RomAdapter {
    @Override
    public RomFamily getRomFamily() {
        return RomFamily.HYPER_OS_3;
    }

    @Override
    public String[] getPowerKeyRuleCandidates() {
        return new String[]{
                "com.android.server.input.shortcut.singlekeyrule.PowerKeyRule",
                "com.android.server.input.shortcut.rule.PowerKeyRule",
                "com.android.server.policy.singlekeyrule.PowerKeyRule"
        };
    }

    @Override
    public String[] getNavGestureCandidates() {
        return new String[]{
                "com.android.systemui.navigationbar.NavigationBarView",
                "com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView",
                "com.android.systemui.shade.NotificationShadeWindowView"
        };
    }

    @Override
    public String[] getJoyoseServiceCandidates() {
        return new String[]{
                "com.xiaomi.joyose.JoyoseService",
                "com.xiaomi.joyose.cloud.CloudService",
                "com.xiaomi.joyose.scheduler.SmartScheduler"
        };
    }

    @Override
    public String[] getCameraScanCandidates() {
        return new String[]{
                "com.android.camera.ui.view.CameraViewfinder",
                "com.android.camera.ui.CameraRootView",
                "com.android.camera.ai.AiSceneAnalyzer"
        };
    }

    @Override
    public String[] getStatusBarViewCandidates() {
        return new String[]{
                "com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView",
                "com.android.systemui.statusbar.phone.CentralSurfacesImpl",
                "com.android.systemui.statusbar.phone.PhoneStatusBarView"
        };
    }

    @Override
    public String getBatteryCycleSysfsPath() {
        // HyperOS 3 supports unified power supply bms or qcom battery gauge
        return "/sys/class/power_supply/bms/battery_cycle";
    }

    @Override
    public boolean supportsDisplayControl() {
        return true;
    }

    /** Returns true if this device runs Android 16 (Baklava). */
    public boolean isAndroid16Baklava() {
        return Build.VERSION.SDK_INT >= 36;
    }

    @Override
    public boolean isSupportedApi(int api) {
        return api >= 35 && api <= 36;
    }
}

package io.github.leekin2.xapps.common.compat;

import android.os.Build;

/**
 * Compatibility adapter for Xiaomi HyperOS 1.0 (Android 13 - 14 / API 33 - 34).
 */
public final class HyperOs1Adapter implements RomAdapter {
    @Override
    public RomFamily getRomFamily() {
        return RomFamily.HYPER_OS_1;
    }

    @Override
    public String[] getPowerKeyRuleCandidates() {
        return new String[]{
                "com.android.server.policy.MiuiSingleKeyRule",
                "com.android.server.policy.singlekeyrule.PowerKeyRule",
                "com.android.server.input.shortcut.singlekeyrule.PowerKeyRule"
        };
    }

    @Override
    public String[] getNavGestureCandidates() {
        return new String[]{
                "com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView",
                "com.android.systemui.navigationbar.NavigationBarView"
        };
    }

    @Override
    public String[] getJoyoseServiceCandidates() {
        return new String[]{
                "com.xiaomi.joyose.JoyoseService",
                "com.xiaomi.joyose.cloud.CloudService"
        };
    }

    @Override
    public String[] getCameraScanCandidates() {
        return new String[]{
                "com.android.camera.ui.view.CameraViewfinder",
                "com.android.camera.Camera"
        };
    }

    @Override
    public String[] getStatusBarViewCandidates() {
        return new String[]{
                "com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView",
                "com.android.systemui.statusbar.phone.PhoneStatusBarView"
        };
    }

    @Override
    public String getBatteryCycleSysfsPath() {
        return "/sys/class/power_supply/bms/battery_cycle";
    }

    @Override
    public boolean supportsDisplayControl() {
        return Build.VERSION.SDK_INT >= 34; // Available only on Android 14+ builds of HyperOS 1.0
    }

    @Override
    public boolean isSupportedApi(int api) {
        return api >= 33 && api <= 34;
    }
}

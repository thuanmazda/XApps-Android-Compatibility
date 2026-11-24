package io.github.leekin2.xapps.common.compat;

/**
 * Compatibility adapter for Xiaomi MIUI 14 (Android 12 - 13 / API 31 - 33).
 */
public final class Miui14Adapter implements RomAdapter {
    @Override
    public RomFamily getRomFamily() {
        return RomFamily.MIUI_14;
    }

    @Override
    public String[] getPowerKeyRuleCandidates() {
        return new String[]{
                "com.android.server.policy.MiuiSingleKeyRule",
                "com.android.server.policy.singlekeyrule.PowerKeyRule",
                "com.android.server.policy.MiuiPhoneWindowManager"
        };
    }

    @Override
    public String[] getNavGestureCandidates() {
        return new String[]{
                "com.android.systemui.statusbar.phone.NavigationBarView",
                "com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView"
        };
    }

    @Override
    public String[] getJoyoseServiceCandidates() {
        return new String[]{
                "com.xiaomi.joyose.JoyoseService",
                "com.miui.powerkeeper.stat.GpuFreqProfile"
        };
    }

    @Override
    public String[] getCameraScanCandidates() {
        return new String[]{
                "com.android.camera.Camera",
                "com.android.camera.ui.view.CameraViewfinder"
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
        return false; // API 31-33 does not use DisplayControl
    }

    @Override
    public boolean isSupportedApi(int api) {
        return api >= 31 && api <= 33;
    }
}

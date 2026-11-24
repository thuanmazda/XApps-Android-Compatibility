package io.github.leekin2.xapps.common.compat;

/**
 * Compatibility adapter for Xiaomi MIUI 13 (Android 11 - 12 / API 30 - 32).
 */
public final class Miui13Adapter implements RomAdapter {
    @Override
    public RomFamily getRomFamily() {
        return RomFamily.MIUI_13;
    }

    @Override
    public String[] getPowerKeyRuleCandidates() {
        return new String[]{
                "com.android.server.policy.MiuiPhoneWindowManager",
                "com.android.server.policy.MiuiSingleKeyRule"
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
                "com.android.camera.module.Camera2Module",
                "com.android.camera.Camera"
        };
    }

    @Override
    public String[] getStatusBarViewCandidates() {
        return new String[]{
                "com.android.systemui.statusbar.phone.PhoneStatusBarView",
                "com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView"
        };
    }

    @Override
    public String getBatteryCycleSysfsPath() {
        return "/sys/class/power_supply/bms/battery_cycle";
    }

    @Override
    public boolean supportsDisplayControl() {
        return false; // DisplayControl was added in Android 14
    }

    @Override
    public boolean isSupportedApi(int api) {
        return api >= 30 && api <= 32;
    }
}

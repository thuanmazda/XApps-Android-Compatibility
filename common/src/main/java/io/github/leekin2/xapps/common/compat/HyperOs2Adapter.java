package io.github.leekin2.xapps.common.compat;

/**
 * Compatibility adapter for Xiaomi HyperOS 2.0 (Android 14 - 15 / API 34 - 35).
 */
public final class HyperOs2Adapter implements RomAdapter {
    @Override
    public RomFamily getRomFamily() {
        return RomFamily.HYPER_OS_2;
    }

    @Override
    public String[] getPowerKeyRuleCandidates() {
        return new String[]{
                "com.android.server.input.shortcut.singlekeyrule.PowerKeyRule",
                "com.android.server.policy.singlekeyrule.PowerKeyRule",
                "com.android.server.policy.MiuiSingleKeyRule"
        };
    }

    @Override
    public String[] getNavGestureCandidates() {
        return new String[]{
                "com.android.systemui.navigationbar.NavigationBarView",
                "com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView"
        };
    }

    @Override
    public String[] getJoyoseServiceCandidates() {
        return new String[]{
                "com.xiaomi.joyose.JoyoseService",
                "com.xiaomi.joyose.cloud.CloudService",
                "com.miui.powerkeeper.stat.GpuFreqProfile"
        };
    }

    @Override
    public String[] getCameraScanCandidates() {
        return new String[]{
                "com.android.camera.ui.view.CameraViewfinder",
                "com.android.camera.ui.CameraRootView"
        };
    }

    @Override
    public String[] getStatusBarViewCandidates() {
        return new String[]{
                "com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView",
                "com.android.systemui.statusbar.phone.CentralSurfacesImpl"
        };
    }

    @Override
    public String getBatteryCycleSysfsPath() {
        return "/sys/class/power_supply/bms/battery_cycle";
    }

    @Override
    public boolean supportsDisplayControl() {
        return true; // Supported across all HyperOS 2.0 builds (API 34-35)
    }

    @Override
    public boolean isSupportedApi(int api) {
        return api >= 34 && api <= 35;
    }
}

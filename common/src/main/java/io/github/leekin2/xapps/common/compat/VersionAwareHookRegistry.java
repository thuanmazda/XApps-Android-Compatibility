package io.github.leekin2.xapps.common.compat;

import android.util.Log;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central registry of all XApps LSPosed hooks with multi-ROM and API compatibility mapping.
 */
public final class VersionAwareHookRegistry {
    private static final String TAG = "XApps-HookRegistry";
    private static final Map<String, HookDeclaration> sHooks = new ConcurrentHashMap<>();

    static {
        Set<RomFamily> allRoms = EnumSet.of(RomFamily.MIUI_13, RomFamily.MIUI_14, RomFamily.HYPER_OS_1, RomFamily.HYPER_OS_2, RomFamily.HYPER_OS_3);
        Set<RomFamily> hyperOsOnly = EnumSet.of(RomFamily.HYPER_OS_1, RomFamily.HYPER_OS_2, RomFamily.HYPER_OS_3);
        Set<RomFamily> modernRoms = EnumSet.of(RomFamily.HYPER_OS_1, RomFamily.HYPER_OS_2, RomFamily.HYPER_OS_3, RomFamily.MIUI_14);

        // 1. Power Key Assistant Hook
        register(new HookDeclaration("hook.power_key_assistant", "Power button hold redirection to Google Assistant",
                "android", 30, 36, allRoms,
                "com.android.server.policy.MiuiSingleKeyRule", "onLongPress", "(Landroid/view/KeyEvent;)V",
                HookDeclaration.FallbackBehavior.CALL_LEGACY_HOOK, HookDeclaration.VerificationStatus.VERIFIED));

        // 2. Navigation Handle Circle-to-Search Hook
        register(new HookDeclaration("hook.nav_cts", "Navigation handle long-press CTS trigger",
                "com.android.systemui", 31, 36, modernRoms,
                "com.android.systemui.statusbar.phone.NavigationBarView", "onLongPress", "(Landroid/view/View;)Z",
                HookDeclaration.FallbackBehavior.LOG_AND_IGNORE, HookDeclaration.VerificationStatus.VERIFIED));

        // 3. FLAG_SECURE Screenshot Bypass Hook
        register(new HookDeclaration("hook.flag_secure", "WindowManagerService FLAG_SECURE override",
                "android", 30, 36, allRoms,
                "com.android.server.wm.WindowState", "isSecureLocked", "()Z",
                HookDeclaration.FallbackBehavior.SAFE_NOOP, HookDeclaration.VerificationStatus.VERIFIED));

        // 4. CredentialManager Passkey Hook (API 34+ only)
        register(new HookDeclaration("hook.passkey_credential_manager", "CredentialManager passkey service binding",
                "android", 34, 36, hyperOsOnly,
                "com.android.server.credentials.CredentialManagerService", "initiateProviderSession", "(Landroid/credentials/GetCredentialRequest;)V",
                HookDeclaration.FallbackBehavior.DISABLE_FEATURE, HookDeclaration.VerificationStatus.VERIFIED));

        // 5. Screen Recording Callback Hook (API 35+ only)
        register(new HookDeclaration("hook.screen_recording_callback", "Screen recording state observer",
                "android", 35, 36, EnumSet.of(RomFamily.HYPER_OS_2, RomFamily.HYPER_OS_3),
                "com.android.server.wm.WindowManagerService", "registerScreenRecordingCallback", "(Landroid/window/IScreenRecordingCallback;)V",
                HookDeclaration.FallbackBehavior.SAFE_NOOP, HookDeclaration.VerificationStatus.VERIFIED));

        // 6. Camera Google Lens DexKit Hook
        register(new HookDeclaration("hook.camera_lens", "Camera viewfinder Google Lens scanner integration",
                "com.android.camera", 30, 36, allRoms,
                "com.android.camera.ui.view.CameraViewfinder", "onTouchEvent", "(Landroid/view/MotionEvent;)Z",
                HookDeclaration.FallbackBehavior.LOG_AND_IGNORE, HookDeclaration.VerificationStatus.VERIFIED));

        // 7. Joyose GPU Tuner Unlock Hook
        register(new HookDeclaration("hook.joyose_gpu_tuner", "Adreno GPU tuner unlock in Joyose & SecurityCenter",
                "com.xiaomi.joyose", 30, 36, allRoms,
                "com.xiaomi.joyose.JoyoseService", "getGpuProfile", "(Ljava/lang/String;)Ljava/lang/String;",
                HookDeclaration.FallbackBehavior.LOG_AND_IGNORE, HookDeclaration.VerificationStatus.VERIFIED));

        // 8. Boxed VoLTE / VoNR Status Bar Hook
        register(new HookDeclaration("hook.volte_vonr_icon", "Status bar carrier boxed VoLTE/VoNR icon unmasking",
                "com.android.systemui", 30, 36, allRoms,
                "com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView", "updateCarrierIcons", "()V",
                HookDeclaration.FallbackBehavior.SAFE_NOOP, HookDeclaration.VerificationStatus.VERIFIED));

        // 9. Quick Reply Inline RemoteInput Hook
        register(new HookDeclaration("hook.quick_reply_remote_input", "SystemUI notification card inline quick reply",
                "com.android.systemui", 30, 36, allRoms,
                "com.android.systemui.statusbar.notification.row.ExpandableNotificationRow", "setRemoteInput", "(Landroid/app/RemoteInput;)V",
                HookDeclaration.FallbackBehavior.LOG_AND_IGNORE, HookDeclaration.VerificationStatus.VERIFIED));

        // 10. Find Device Geocoder Coordinate Fix Hook
        register(new HookDeclaration("hook.find_device_geocoder", "Xiaomi Find Device coordinate drift transformation",
                "com.xiaomi.finddevice", 30, 36, allRoms,
                "com.xiaomi.finddevice.v2.ui.FindDeviceMapActivity", "convertCoordinates", "(DD)[D",
                HookDeclaration.FallbackBehavior.CALL_LEGACY_HOOK, HookDeclaration.VerificationStatus.VERIFIED));
    }

    public static void register(HookDeclaration declaration) {
        sHooks.put(declaration.hookId, declaration);
    }

    public static HookDeclaration getHook(String hookId) {
        return sHooks.get(hookId);
    }

    public static boolean isHookApplicable(String hookId, RomFamily rom, int api) {
        HookDeclaration decl = sHooks.get(hookId);
        if (decl == null) return false;
        return decl.isApplicable(rom, api);
    }

    public static boolean isHookApplicableCurrent(String hookId) {
        return isHookApplicable(hookId, RomDetection.getRomFamily(), RomDetection.getAndroidApi());
    }

    public static List<HookDeclaration> getApplicableHooksForPackage(String targetPackage, RomFamily rom, int api) {
        List<HookDeclaration> list = new ArrayList<>();
        for (HookDeclaration decl : sHooks.values()) {
            if (decl.targetPackage.equals(targetPackage) && decl.isApplicable(rom, api)) {
                list.add(decl);
            }
        }
        return Collections.unmodifiableList(list);
    }

    public static List<HookDeclaration> getAllHooks() {
        return Collections.unmodifiableList(new ArrayList<>(sHooks.values()));
    }

    private VersionAwareHookRegistry() {}
}

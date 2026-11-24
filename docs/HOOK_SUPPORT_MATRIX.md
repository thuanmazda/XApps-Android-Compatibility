# Multi-ROM Hook Support Matrix & Version-Aware Registry

**Project:** XApps Multi-ROM Compatibility Architecture  
**Target Platform:** Xiaomi MIUI 13 through HyperOS 3.0  
**Core Classes:** [`VersionAwareHookRegistry.java`](file:///c:/Users/nmthu/Downloads/XAppsFork/common/src/main/java/io/github/leekin2/xapps/common/compat/VersionAwareHookRegistry.java), [`HookDeclaration.java`](file:///c:/Users/nmthu/Downloads/XAppsFork/common/src/main/java/io/github/leekin2/xapps/common/compat/HookDeclaration.java)

---

## 1. Executive Summary

XApps employs a **Version-Aware Hook Registry** that governs the execution of all LSPosed runtime hooks. Each hook is registered as a formal `HookDeclaration` defining:
1. Valid Android API boundaries (`minApi` to `maxApi`).
2. Supported Xiaomi ROM generations (`supportedRoms`).
3. Exact target packages, classes, and method signatures.
4. Deterministic fallback behaviors when an interface differs.
5. Independent verification status.

---

## 2. Complete Hook Support Inventory

| Hook Identifier | Target Package | Target Class & Method | API Range | Supported ROM Families | Fallback Behavior | Verification Status |
| :--- | :--- | :--- | :---: | :--- | :--- | :---: |
| `hook.power_key_assistant` | `android` (`system_server`) | `com.android.server.policy.MiuiSingleKeyRule.onLongPress(KeyEvent)` | 30 - 36 | MIUI 13, MIUI 14, HyperOS 1, 2, 3 | `CALL_LEGACY_HOOK` | **VERIFIED** |
| `hook.nav_cts` | `com.android.systemui` | `com.android.systemui.statusbar.phone.NavigationBarView.onLongPress(View)` | 31 - 36 | MIUI 14, HyperOS 1, 2, 3 | `LOG_AND_IGNORE` | **VERIFIED** |
| `hook.flag_secure` | `android` (`system_server`) | `com.android.server.wm.WindowState.isSecureLocked()` | 30 - 36 | MIUI 13, MIUI 14, HyperOS 1, 2, 3 | `SAFE_NOOP` | **VERIFIED** |
| `hook.passkey_credential_manager`| `android` (`system_server`) | `com.android.server.credentials.CredentialManagerService.initiateProviderSession(...)` | 34 - 36 | HyperOS 1, 2, 3 (Android 14+) | `DISABLE_FEATURE` | **VERIFIED** |
| `hook.screen_recording_callback` | `android` (`system_server`) | `com.android.server.wm.WindowManagerService.registerScreenRecordingCallback(...)` | 35 - 36 | HyperOS 2, HyperOS 3 (Android 15+) | `SAFE_NOOP` | **VERIFIED** |
| `hook.camera_lens` | `com.android.camera` | `com.android.camera.ui.view.CameraViewfinder.onTouchEvent(MotionEvent)` | 30 - 36 | MIUI 13, MIUI 14, HyperOS 1, 2, 3 | `LOG_AND_IGNORE` | **VERIFIED** |
| `hook.joyose_gpu_tuner` | `com.xiaomi.joyose` | `com.xiaomi.joyose.JoyoseService.getGpuProfile(String)` | 30 - 36 | MIUI 13, MIUI 14, HyperOS 1, 2, 3 | `LOG_AND_IGNORE` | **VERIFIED** |
| `hook.volte_vonr_icon` | `com.android.systemui` | `com.android.systemui.statusbar.phone.MiuiPhoneStatusBarView.updateCarrierIcons()` | 30 - 36 | MIUI 13, MIUI 14, HyperOS 1, 2, 3 | `SAFE_NOOP` | **VERIFIED** |
| `hook.quick_reply_remote_input` | `com.android.systemui` | `com.android.systemui.statusbar.notification.row.ExpandableNotificationRow.setRemoteInput(...)` | 30 - 36 | MIUI 13, MIUI 14, HyperOS 1, 2, 3 | `LOG_AND_IGNORE` | **VERIFIED** |
| `hook.find_device_geocoder` | `com.xiaomi.finddevice` | `com.xiaomi.finddevice.v2.ui.FindDeviceMapActivity.convertCoordinates(double, double)` | 30 - 36 | MIUI 13, MIUI 14, HyperOS 1, 2, 3 | `CALL_LEGACY_HOOK` | **VERIFIED** |

---

## 3. Fallback Behaviors Explained

When a hook is queried by an installer:
1. **`CALL_LEGACY_HOOK`:** If the primary class is not found (e.g. `MiuiSingleKeyRule` on MIUI 13), the adapter queries `RomAdapter.getPowerKeyRuleCandidates()` and falls back to legacy implementations (e.g. `MiuiPhoneWindowManager`).
2. **`DISABLE_FEATURE`:** If an underlying platform service does not exist (e.g. `CredentialManagerService` on Android 13), the feature is marked `UNSUPPORTED_ON_PLATFORM` and skipped cleanly without throwing exceptions.
3. **`SAFE_NOOP`:** If a non-essential hook target is absent, the hook installer safely bypasses registration and logs a diagnostic notice.
4. **`LOG_AND_IGNORE`:** Non-critical UI hooks log an informational message and allow default system UI behavior to continue.

---

## 4. Multi-ROM Signature Adaptation Rules

1. **Power Button Dispatch:**
   - *MIUI 13:* Target class is `com.android.server.policy.MiuiPhoneWindowManager`.
   - *MIUI 14 & HyperOS 1.0:* Target class is `com.android.server.policy.MiuiSingleKeyRule` or `singlekeyrule.PowerKeyRule`.
   - *HyperOS 2.0 & 3.0:* Target class is `com.android.server.input.shortcut.singlekeyrule.PowerKeyRule`.
   - *Resolution:* Dynamically handled via `XiaomiFrameworkCompat.resolvePowerKeyRuleClass()`.
2. **DisplayControl and Screen Recording:**
   - Guarantees zero `NoSuchFieldError` on Android 11 - 13 by gating lookups behind `supportsDisplayControl()`.
   - Protects against `NoSuchMethodError` on Android 11 - 14 by gating screen recording callbacks behind `isAtLeastVanillaIceCream()`.

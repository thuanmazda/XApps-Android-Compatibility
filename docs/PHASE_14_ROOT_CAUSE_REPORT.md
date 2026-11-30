# PHASE 14 ROOT-CAUSE REPORT: XGOOGLE WALLET DOUBLE-PRESS POWER HOTFIX

**Project:** XApps Android 13 Compatibility Port (`XApps-Android-Compatibility`)  
**Branch / HEAD:** `android13-port` (`c7b32a2`) vs `upstream/main` (`e68b002`)  
**Target Device (Live Inspected):** Xiaomi Mi 10S (`5e4b5f4d`, `thyme` / `M2102J2SC`)  
**Target ROM:** Xiaomi HyperOS 1.0 China (`Xiaomi/thyme/thyme:13/TKQ1.221114.001/V816.0.4.0.TGACNXM:user/release-keys`)  
**Platform / Runtime:** Android 13 (API 33), `ro.mi.os.version.name=OS1.0`, `ro.miui.ui.version.name=V816`, `ro.miui.region=CN`, `arm64-v8a`, APatch `115404` + Zygisk Next `1.5.2 (864)` + LSPosed `v2.2.1 (7912)` API 102  
**Audit Mode:** Strictly read-only code audit, DEX bytecode disassembly (`miui-services.jar`, `services.jar`, `framework.jar`, `MiuiSystemUI.apk`, `Settings.apk`, `SecurityCoreAdd.apk`, `MiuiInputSettings_MIUI15.apk`), and live device `dumpsys` / LSPosed log inspection. No device state or source files modified.  
**Status:** **ROOT CAUSES CONFIRMED WITH EMPIRICAL BYTECODE & LIVE LOG PROOF — READY FOR PHASE 16 MINIMAL HOTFIX**

---

## 1. Executive Summary & Classification

- **Symptom:** On Xiaomi Mi 10S running HyperOS 1.0 China (Android 13 / API 33) with XGoogle's Google Wallet switch enabled (`feature_wallet=true`, `double_click_power_key=launch_QAW_wallet`, `nfc_payment_default_component=com.google.android.gms/com.google.android.gms.tapandpay.hce.service.TpHceService`), double-pressing the physical power button does not open Google Wallet (from unlocked screen, lock screen, or screen-off).
- **Root-Cause Classification:** **Android 13 (API 33) / HyperOS 1.0 China ROM-specific upstream incompatibility** — **NOT** a port regression.
  - `git diff upstream/main..HEAD` confirms **zero** Wallet or double-press power files were modified during Phases 1–13; all Wallet code on `android13-port` is byte-for-byte identical to `upstream/main` (`e68b002`).
  - Upstream XGoogle (`WalletPowerHooks.kt`, `PowerKeyWalletOption.kt`, `CompanionInstaller.java`) was written strictly against **HyperOS 2–4 / Android 15–16 (API 35–36)** framework and SystemUI APIs (`ShortCutActionsUtils#launchDefaultWallet()`, `CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected()`, `Settings.System.double_click_power_key="launch_QAW_wallet"`, and `com.miui.securitycore` `DoubleClickPowerKeySettingsActivity`), **all of which are absent on Android 13 / HyperOS 1.0**.
  - Prior Phase 3 documentation (`docs/XGOOGLE_FEATURE_MATRIX.md:22`) inaccurately recorded `WalletPowerHooks` as hooking `PhoneWindowManager` ("Compatible (Native)"), and `tests/xgoogle/XGoogleFeatureTest.java:137-156` tested a fabricated action string (`org.chromium.arc.pay.action.QUICK_DRAW`) rather than actual `WalletPowerPolicy` / `WalletPowerHooks` bindings.

---

## 2. Live Mi 10S Empirical Evidence (Read-Only)

Captured directly from attached Mi 10S (`5e4b5f4d`):

### 2.1 Live System Properties & Settings State
```text
ro.build.version.release = 13
ro.build.version.sdk     = 33
ro.mi.os.version.name    = OS1.0
ro.miui.ui.version.name  = V816
ro.miui.region           = CN
ro.build.fingerprint     = Xiaomi/thyme/thyme:13/TKQ1.221114.001/V816.0.4.0.TGACNXM:user/release-keys

settings get system double_click_power_key          => launch_QAW_wallet
settings get system long_press_power_key            => none
settings get secure nfc_payment_default_component   => com.google.android.gms/com.google.android.gms.tapandpay.hce.service.TpHceService
cmd role get-role-holders --user 0 android.app.role.WALLET => Unknown command: get-role-holders
```
- `/data/adb/xgoogle_double_click_power_key` = `none`
- `xgoogle_ui.xml` has `feature_wallet=true`
- Installed Google Wallet: `com.google.android.apps.walletnfcrel` `versionName=26.44.1009480308` (`versionCode=934023188`); `PresentationModeActivity` with intent filter action `com.google.android.apps.wallet.main.QUICKDRAW` resolves cleanly.
- `appops get com.google.android.apps.walletnfcrel`: `MIUIOP(10020): ignore` (`OP_SHOW_WHEN_LOCKED`), `MIUIOP(10021): ignore` (background start), `MIUIOP(10008): ignore`.

### 2.2 Live `dumpsys window policy` State
```text
SingleKey rules:
  KeyCode=KEYCODE_POWER, LongPress=true, VeryLongPress=false, MaxMultiPressCount=1
...
MiuiKeyShortcutManager
  mLongPressPower=none
  mDoubleClickPower=launch_QAW_wallet
```
> **Note:** On HyperOS 1.0 (Android 13), `MaxMultiPressCount=1` on `SingleKeyGestureDetector` is **normal** — double-press power is **not** handled by `SingleKeyGestureDetector` or a `PowerKeyRule` class; it is handled directly by `BaseMiuiPhoneWindowManager#interceptPowerKey` and `interceptPowerKeyUp` (verified via DEX bytecode in Section 3).

### 2.3 Live LSPosed Logs (`/data/adb/lspd/log/modules_*.log`)
```text
I (system)[...WalletPowerHooks] Tap-to-pay screen may show over the HyperOS lock screen
W (system)[...WalletPowerHooks] HyperOS wallet binding unavailable; original behavior retained
  java.lang.NoSuchMethodException: com.miui.server.input.util.ShortCutActionsUtils#launchDefaultWallet()

W (com.android.systemui)[...WalletPowerHooks] SystemUI wallet binding unavailable; original behavior retained
  java.lang.NoSuchMethodException: com.android.systemui.statusbar.phone.CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected()

W (com.miui.securitycore.remote)[...PowerKeyWalletOption] Power key screen unavailable; no Google Wallet option
  java.lang.ClassNotFoundException: com.miui.miinput.gesture.powerkey.DoubleClickPowerKeySettingsActivity

I (com.google.android.apps.walletnfcrel)[...AssistantBridge] WALLET Open Wallet asks for the lock on the tap-to-pay screen
I (com.google.android.apps.walletnfcrel)[...WalletPowerHooks] Tap-to-pay screen shows over the lock screen
```

---

## 3. End-to-End Event Chain & Exact Break Points

### 3.1 Complete Event Chain on Android 13 / HyperOS 1.0 China

```text
Physical Power Button Press (KEYCODE_POWER = 26)
  │
  ▼ [system_server — miui-services.jar]
com.android.server.policy.MiuiPhoneWindowManager#interceptKeyBeforeQueueing(KeyEvent, int policyFlags)
  │ computes: boolean isScreenOn = (policyFlags & 0x20000000 /* FLAG_INTERACTIVE */) != 0
  ▼
com.android.server.policy.BaseMiuiPhoneWindowManager#interceptKeyBeforeQueueingInternal(KeyEvent, int, boolean isScreenOn)
  │
  ├── ACTION_DOWN ──► BaseMiuiPhoneWindowManager#interceptPowerKey(KeyEvent event, boolean isScreenOn)
  │     • Tracks mPressPowerKeyCount within 300ms window (elapsedRealtime() - mLastPowerDown < 300)
  │     • When mPressPowerKeyCount == 2, queries fn = mMiuiKeyShortcutManager.getFunction("double_click_power_key")
  │     • Checks ONLY 4 hardcoded branches:
  │         1. "launch_camera"    -> ShortCutActionsUtils.triggerFunction("launch_camera", "power_double_tap", null, true)
  │         2. "turn_on_torch"    -> ShortCutActionsUtils.triggerFunction("turn_on_torch", "double_click_power_key", null, true)
  │         3. mMiuiKeyShortcutManager.needDelayPowerKey()  ◄══ [BREAK POINT #1: returns FALSE for "launch_QAW_wallet"]
  │              • ONLY true for "mi_pay" | "au_pay" | "google_pay"
  │              • If true && isScreenOn  -> mHandler.post(mDoubleClickPowerRunnable) (or postDelayed 500ms for au_pay+SOS)
  │              • If true && !isScreenOn -> interceptWhenScreenOff = true (NO runnable posted!)  ◄══ [EDGE BREAK POINT #4]
  │              • Always removes MSG_KEY_DELAY_POWER (what = 2)
  │         4. "launch_smarthome" -> ShortCutActionsUtils.triggerFunction("launch_smarthome", "double_click_power_key", bundle, true)
  │     • "launch_QAW_wallet" falls through all 4 branches -> NOTHING DISPATCHED!
  │
  └── ACTION_UP   ──► BaseMiuiPhoneWindowManager#interceptPowerKeyUp(KeyEvent event, int policyFlags, boolean isScreenOn)
        • Requires mMiuiKeyShortcutManager.needDelayPowerKey() == true  ◄══ [BREAK POINT #1 also blocks Press-1 sleep delay]
        • Press-1 UP (when mPowerManager.isScreenOn()): delays screen-off by (300ms - elapsed) via MSG_KEY_DELAY_POWER (what=2)
        • Press-1 UP (when !mPowerManager.isScreenOn()): returns false (lets wake-up Press-1 UP finish)
        • Press-2 UP (mPressPowerKeyCount == 2): unconditionally adds FLAG_CANCELED (0x20) & returns true (prevents screen sleep)

  [If needDelayPowerKey() had returned true and mDoubleClickPowerRunnable ran:]
  ▼
BaseMiuiPhoneWindowManager$$ExternalSyntheticLambda3#run()
  -> BaseMiuiPhoneWindowManager#lambda$new$1()
  -> ShortCutActionsUtils.getInstance(mContext).triggerFunction(
         mMiuiKeyShortcutManager.getFunction("double_click_power_key"),
         "double_click_power", null, false)
  ▼
com.miui.server.input.util.ShortCutActionsUtils#triggerFunction(String, String, Bundle, boolean, String)
  • Recognizes "au_pay" -> launchAuPay(), "google_pay" -> launchGooglePay() [STUBBED: return false], "mi_pay" -> launchMiPay(String)
  • NO "launch_QAW_wallet" branch; NO launchDefaultWallet() method!  ◄══ [BREAK POINT #2: XGoogle hook fails NoSuchMethodException]

  [Parallel AOSP 15+ Gesture Path — ABSENT ON ANDROID 13:]
com.android.server.GestureLauncherService (services.jar: API 33 has camera + emergency gestures ONLY)
  -> com.android.systemui.statusbar.phone.CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected()
                                                                       ◄══ [BREAK POINT #3: method absent on API 33 SystemUI]

  [Lock-Screen Presentation — ALREADY WORKING ONCE LAUNCHED:]
WalletPowerHooks.openGoogleWallet(context, currentUser())
  -> Context.startActivityAsUser(Intent("com.google.android.apps.wallet.main.QUICKDRAW")
       .setClassName("com.google.android.apps.walletnfcrel", "com.google.android.apps.wallet.pmode.PresentationModeActivity")
       .addFlags(NEW_TASK | CLEAR_TOP | NO_HISTORY | EXCLUDE_FROM_RECENTS), userHandle)
  -> [system_server] ActivityRecord#canShowWhenLocked() hook returns true (overrides ActivityRecordImpl MIUIOP(10020))
  -> [walletnfcrel]  WalletPowerHooks.showOverLockScreen() sets setShowWhenLocked(true), setTurnScreenOn(true), finishes on SCREEN_OFF
  -> [walletnfcrel]  WalletPreviewHooks defers KeyguardManager.requestDismissKeyguard() until window focus (preserves real PIN/biometric auth)
```

---

## 4. Confirmed Root Causes & Secondary Defects

### Root Cause #1 (Primary — `system_server` Key Gate): `MiuiKeyShortcutManager#needDelayPowerKey()` Rejects `"launch_QAW_wallet"`
- **Source (`CompanionInstaller.java:80-84`):** Enabling XGoogle's Wallet switch executes `settings put system double_click_power_key launch_QAW_wallet`.
- **ROM Bytecode (`com.android.server.policy.MiuiKeyShortcutManager#needDelayPowerKey()Z`, `miui-services.jar` offset `0x24247c`):**
  - Calls `getFunction("double_click_power_key")` and switches strictly on `"mi_pay"`, `"au_pay"`, `"google_pay"`.
  - Returns `false` for `"launch_QAW_wallet"`.
- **Impact:**
  1. In `BaseMiuiPhoneWindowManager#interceptPowerKeyUp`, Press-1 while screen-on is **not** delayed, so the screen turns off on Press-1.
  2. In `BaseMiuiPhoneWindowManager#interceptPowerKey`, Press-2 falls through all 4 branches; `mDoubleClickPowerRunnable` and `ShortCutActionsUtils#triggerFunction` are **never called**.

### Root Cause #2 (Primary — `system_server` Action Hook): `ShortCutActionsUtils#launchDefaultWallet()` Does Not Exist on HyperOS 1.0
- **Source (`WalletPowerHooks.kt:107-124`):** Hooks `com.miui.server.input.util.ShortCutActionsUtils#launchDefaultWallet()` (a HyperOS 2–4 / Android 15 `ROLE_WALLET` method).
- **ROM Bytecode (`miui-services.jar`):** `ShortCutActionsUtils` has **no** `launchDefaultWallet()` method and **no** `"launch_QAW_wallet"` branch in `triggerFunction(...)`. Furthermore, `ShortCutActionsUtils#launchGooglePay()Z` (offset `0x357d88`) is stubbed out on China ROM to `return false`.
- **Impact:** `ModernReflect.findAndHookMethod` throws `NoSuchMethodException`, caught and logged by `runCatching` (`"HyperOS wallet binding unavailable; original behavior retained"`).

### Root Cause #3 (Primary — `com.android.systemui` Fallback Hook): `CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected()` Does Not Exist on Android 13
- **Source (`WalletPowerHooks.kt:151-166`):** Hooks `com.android.systemui.statusbar.phone.CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected()`.
- **ROM Bytecode (`MiuiSystemUI.apk` & `services.jar`):** Android 13 `GestureLauncherService` only supports camera double-tap and emergency 5-tap gestures; `CentralSurfacesCommandQueueCallbacks` only has `onCameraLaunchGestureDetected(I)` and `onEmergencyActionLaunchGestureDetected()`. `onWalletLaunchGestureDetected()` was introduced in Android 15 QPR1 / API 35+.
- **Impact:** Throws `NoSuchMethodException` at SystemUI load time, leaving **zero** active power double-press hooks across both `system_server` and SystemUI. (`WalletPowerHooks.listenForShortcut()` for `KeyguardLaunchActivity` still registers cleanly because it runs before the failing lookup.)

### Root Cause #4 (Screen-Off Timing Edge Case — `system_server`): `BaseMiuiPhoneWindowManager#interceptPowerKey` Drops Press-2 When `isScreenOn == false`
- **ROM Bytecode (`BaseMiuiPhoneWindowManager#interceptPowerKey(KeyEvent, boolean)` offsets `0x0156`–`0x018e`):**
  - Inside `if (mMiuiKeyShortcutManager.needDelayPowerKey())`:
    - If `isScreenOn == true`: posts `mDoubleClickPowerRunnable` to `mHandler` and removes `MSG_KEY_DELAY_POWER (2)`.
    - If `isScreenOn == false`: sets local `interceptWhenScreenOff = true`, removes `MSG_KEY_DELAY_POWER (2)`, returns `true` (so caller adds `FLAG_CANCELED`), and **does NOT post `mDoubleClickPowerRunnable`**.
  - On screen-off double-press, Press-1 wakes the screen via AOSP `PhoneWindowManager`; if Press-2 arrives quickly before `InputDispatcher` updates `FLAG_INTERACTIVE`, `isScreenOn` is still `false` and the double-press is dropped.

### Secondary Defect #5 (Settings UI — `PowerKeyWalletOption.kt`): Wrong Package & Activity on HyperOS 1.0
- **Source (`PowerKeyWalletOption.kt:15-34`, `MigrationEntry.kt:18-21`, `FeatureScopes.java:35`):** Targets `com.miui.securitycore` / `com.miui.miinput.gesture.powerkey.DoubleClickPowerKeySettingsActivity` (HyperOS 2+ layout).
- **ROM Bytecode:** `SecurityCoreAdd.apk` (`com.miui.securitycore`) has zero `miinput` or double-click power classes (`ClassNotFoundException` in LSPosed log). On HyperOS 1.0 China, Gesture Shortcuts UI lives in standalone package **`com.miui.miinput`** (`/product/app/MiuiInputSettings_MIUI15/MiuiInputSettings_MIUI15.apk`) -> `com.miui.miinput.gesture.GestureShortcutSettingsSelectActivity` (hosting obfuscated fragment `Lw/b;`, `title_key` extra; unconditionally adds `"google_pay"` to hidden list `Lq/g;.g`, mirroring legacy `com.android.settings.MiuiShortcut$Key.mHidenPreferenceList`).
- **Impact:** Cosmetic / Settings picker only — core power double-press works without it because XGoogle writes `double_click_power_key` directly via `CompanionInstaller.applyHyperOsWalletPower`.

### Secondary Defect #6 (Wallet Process Edge Cases — `WalletPowerHooks.kt` & `WalletPreviewHooks.java`)
- **`WalletPowerHooks.kt:37-42`:** Registers an `ACTION_SCREEN_OFF` `BroadcastReceiver` on `activity` in `beforeHookedMethod(callActivityOnCreate)` that is never unregistered if the user closes QuickDraw before screen-off (`IntentReceiverLeaked` risk).
- **`WalletPreviewHooks.java:75-77`:** Suppresses `activity.finish()` / `finishAndRemoveTask()` whenever `holding == true`; if the screen turns off while an "Open Wallet" unlock prompt is pending, `ACTION_SCREEN_OFF` receiver's `activity.finish()` is blocked unless `holding` is cleared.

---

## 5. Verified Live Android 13 / HyperOS 1.0 Signatures (Phase 16 Reference)

Every class, field, and method below was verified via `dexdump` directly against Mi 10S `V816.0.4.0.TGACNXM`:

### 5.1 `com.android.server.policy.MiuiKeyShortcutManager` (`miui-services.jar`)
| Member | Signature / Type | Access | Verified Behavior |
|---|---|---|---|
| `needDelayPowerKey` | `()Z` | `PUBLIC` | Calls `getFunction("double_click_power_key")`; returns `true` iff `"mi_pay"`, `"au_pay"`, or `"google_pay"`. |
| `getFunction` | `(Ljava/lang/String;)Ljava/lang/String;` | `PUBLIC` | Looks up `mCombinationRuleHashMap` then `mSingleKeyRuleHashMap` (`MiuiSingleKeyRule#getFunction()`); returns `"none"` if null. |

### 5.2 `com.android.server.policy.BaseMiuiPhoneWindowManager` (`miui-services.jar`)
| Member | Signature / Type | Access | Verified Behavior / Notes |
|---|---|---|---|
| `mPressPowerKeyCount` | `I` | `PRIVATE` | Incremented when `0 < now - mLastPowerDown < 300`; reset to `1` otherwise. |
| `mLastPowerDown` | `J` | `PRIVATE` | Updated to `SystemClock.elapsedRealtime()` on every power `ACTION_DOWN`. |
| `mPressPowerKeyTime` | `J` | `PRIVATE` | Set to `event.getDownTime()`. |
| `mKeyPressed` | `I` | `PRIVATE` | Bitmask of currently pressed keys (`KEYCODE_POWER` bitmask used in `interceptPowerKeyUp`). |
| `mHandler` | `Landroid/os/Handler;` | `PROTECTED` | Handles `MSG_KEY_DELAY_POWER (2)` and receives `mDoubleClickPowerRunnable`. |
| `mDoubleClickPowerRunnable` | `Ljava/lang/Runnable;` | `PRIVATE FINAL` | `BaseMiuiPhoneWindowManager$$ExternalSyntheticLambda3` -> calls `lambda$new$1()`. |
| `mMiuiKeyShortcutManager` | `Lcom/android/server/policy/MiuiKeyShortcutManager;` | `PROTECTED` | Queried for `getFunction("double_click_power_key")` and `needDelayPowerKey()`. |
| `mPowerMessage` | `Landroid/os/Message;` | `PRIVATE` | Saved delayed Press-1 UP message when `mPowerManager.isScreenOn()`. |
| `mPowerManager` | `Landroid/os/PowerManager;` | Inherited (`PhoneWindowManager`) | Accessed via superclass hierarchy (`ModernReflect.findField` walks superclasses). |
| `interceptPowerKey` | `(Landroid/view/KeyEvent;Z)Z` | `PRIVATE` | Arg 0: `KeyEvent event`, Arg 1: `boolean isScreenOn` (`FLAG_INTERACTIVE`). `interceptWhenScreenOff` is a **local variable** (`reg=6`), not a field. |
| `interceptPowerKeyUp` | `(Landroid/view/KeyEvent;IZ)Z` | `PRIVATE` | Delays Press-1 UP only when `mPowerManager.isScreenOn()`; unconditionally cancels (`FLAG_CANCELED`) Press-2 UP for both screen-on and screen-off. |
| `lambda$new$1$com-android-server-policy-BaseMiuiPhoneWindowManager` | `()V` | `SYNTHETIC` | Calls `ShortCutActionsUtils.getInstance(mContext).triggerFunction(fn, "double_click_power", null, false)`. |

### 5.3 `com.miui.server.input.util.ShortCutActionsUtils` (`miui-services.jar`)
| Member | Signature / Type | Access | Verified Behavior / Notes |
|---|---|---|---|
| `mContext` | `Landroid/content/Context;` | `PRIVATE` | System server `Context`. |
| `mPowerManager` | `Landroid/os/PowerManager;` | `PRIVATE` | Used by `launchCamera` (`mPowerManager.wakeUp(uptimeMillis, 5, action)`). |
| `mHandler` | `Landroid/os/Handler;` | `PRIVATE` | Internal handler. |
| `mHapticFeedbackUtil` | `Lmiui/util/HapticFeedbackUtil;` | `PRIVATE` | Used by `triggerHapticFeedback`. |
| `getInstance` | `(Landroid/content/Context;)Lcom/miui/server/input/util/ShortCutActionsUtils;` | `PUBLIC STATIC` | Singleton accessor. |
| `triggerFunction` (4-arg) | `(Ljava/lang/String;Ljava/lang/String;Landroid/os/Bundle;Z)Z` | `PUBLIC` | Delegates directly to 5-arg `triggerFunction(..., null)`. |
| `triggerFunction` (5-arg) | `(Ljava/lang/String;Ljava/lang/String;Landroid/os/Bundle;ZLjava/lang/String;)Z` | `PUBLIC` | Central shortcut dispatcher. Hook this overload once to cover all 4-arg and 5-arg callers without double-firing. |
| `launchGooglePay` | `()Z` | `PRIVATE` | Stubbed to `return false` on China ROM. |
| `launchMiPay` | `(Ljava/lang/String;)Z` | `PRIVATE` | Launches `com.miui.tsmclient` with `com.miui.intent.action.DOUBLE_CLICK`. |
| `triggerHapticFeedback` | `(ZLjava/lang/String;Ljava/lang/String;ZLjava/lang/String;)V` | `PRIVATE` | Called at end of 5-arg `triggerFunction`. |

### 5.4 `com.android.server.wm.ActivityRecord` (`services.jar`) & `android.os.PowerManager` (`framework.jar`)
| Class / Member | Signature / Type | Access / Hidden-API | Verified Notes |
|---|---|---|---|
| `ActivityRecord#mActivityComponent` | `Landroid/content/ComponentName;` | `FINAL` | Verified present; used by `WalletPowerHooks.showQuickDrawWhenLocked`. |
| `ActivityRecord#intent` | `Landroid/content/Intent;` | `FINAL` | Verified present; used by `WalletPowerHooks.showQuickDrawWhenLocked`. |
| `ActivityRecord#canShowWhenLocked` | `()Z` | Package-private | Delegates to `private static canShowWhenLocked(ActivityRecord)` -> `ActivityRecordImpl#canShowWhenLocked(AppOpsManager, int, String, String)` (`MIUIOP(10020)`). Existing hook works live. |
| `ActivityRecord#canTurnScreenOn` | `()Z` | Package-private | Checks `getTurnScreenOnFlag()`, `mCurrentLaunchCanTurnScreenOn`, `getRootTask() != null`, `KeyguardController#checkKeyguardVisibility(this)`. |
| `ActivityRecord#setShowWhenLocked` | `(Z)V` | Package-private | Sets `mShowWhenLocked`. |
| `ActivityRecord#setTurnScreenOn` | `(Z)V` | Package-private | Sets `mTurnScreenOn`. |
| `PowerManager#isInteractive` | `()Z` | `PUBLIC` (`SDK,TEST-API`) | Public SDK method. |
| `PowerManager#wakeUp(long, int, String)` | `(JILjava/lang/String;)V` | `PUBLIC` (`BLOCKED`) | Callable inside `system_server` (where hidden-API enforcement is disabled process-wide; used directly by `ShortCutActionsUtils`), but fallback to `wakeUp(long, String)` (`UNSUPPORTED`) inside `runCatching` is recommended for maximum resilience. |
| `PowerManager#wakeUp(long, String)` | `(JLjava/lang/String;)V` | `PUBLIC` (`UNSUPPORTED`) | Greylisted fallback overload on API 33. |

---

## 6. Upstream Comparison (`upstream/main` vs `android13-port`)

| File | Changed on `android13-port`? | Assessment |
|---|---|---|
| `WalletPowerHooks.kt`, `PowerKeyWalletOption.kt`, `WalletPowerPolicy.java`, `WalletPreviewHooks.java`, `WalletPayment.java`, `KeyguardLaunchActivity.java`, `CompanionInstaller.java`, `XGoogleModule.java`, `MigrationEntry.kt`, `MainActivity.kt` | **NO** (0 diff vs `upstream/main` `e68b002`) | Zero port regression. Upstream itself lacks Android 13 / HyperOS 1.0 support for double-press power Wallet routing. |
| `PowerKeyAssistantHooks.kt` | Yes (long-press only) | Only inspects `long_press_power_key`; never touches `double_click_power_key`. (Bonus finding: on HyperOS 1.0 `MiuiSingleKeyRule` only has 0-arg `getFunction()`, while 1-arg `getFunction(String)` is on `MiuiKeyShortcutManager`, so zero interference.) |

---

## 7. Alternative Hypotheses Ruled Out

1. **Android 13 port regression in `PowerKeyAssistantHooks.kt`:** Ruled out — filters strictly on `"long_press_power_key"` (`PowerKeyAssistantHooks.kt:58`) and does not touch `"double_click_power_key"`.
2. **`Context.RECEIVER_EXPORTED` crash on API 33 (`WalletPowerHooks.kt:42,146`):** Ruled out — `RECEIVER_EXPORTED` was introduced in Android 13 (API 33) and live LSPosed logs confirm `WalletPowerHooks.showOverLockScreen()` succeeded.
3. **`WalletPayment.ensureGoogle()` fails because `android.app.role.WALLET` is missing on API 33:** Ruled out — `WalletPayment.java:39` checks `roles.isRoleAvailable(ROLE_WALLET)` (`false` on API 33), skips `cmd role`, and cleanly sets `nfc_payment_default_component` (verified active on live Mi 10S).
4. **Android 11+ `<queries>` package visibility hides Google Wallet or GMS:** Ruled out — `xgoogle/src/main/AndroidManifest.xml:13,16,21,31` declares `<package>` entries for `walletnfcrel`, `gms`, `securitycore`, `systemui`, and `<intent>` for `HOST_APDU_SERVICE`.
5. **`SystemCompatibility.isSupported()` or `FeatureCapabilityRegistry` gates Wallet off on HyperOS 1.0:** Ruled out — `ro.mi.os.version.name=OS1.0` satisfies `SystemCompatibility.isHyperOs()`, `FeatureCapabilityRegistry` is not referenced by Wallet hooks, and `feature_wallet=true` on live Mi 10S.
6. **Xiaomi Pay (`com.miui.tsmclient`) or another China ROM shortcut preempts power double-press:** Ruled out — `com.miui.tsmclient` only receives `com.miui.intent.action.DOUBLE_CLICK` when `double_click_power_key == "mi_pay"` (`ShortCutActionsUtils#launchMiPay`); no passive power-key preemption exists.
7. **Google Wallet `PresentationModeActivity` (`QUICKDRAW`) missing/renamed:** Ruled out — verified via `dumpsys package com.google.android.apps.walletnfcrel` on live Mi 10S (`v26.44.1009480308`).
8. **LSPosed module disabled or `walletnfcrel` missing from scope:** Ruled out on live Mi 10S — LSPosed `v2.2.1` API 102 is connected to `system_server`, `SystemUI`, and `walletnfcrel` (both `WalletPreviewHooks` and `WalletPowerHooks.showOverLockScreen` loaded cleanly).

---

## 8. Minimal Recommended Fix Blueprint (Phase 16 — No Source Edits Made Yet)

Preserve `"launch_QAW_wallet"` as the `Settings.System.double_click_power_key` value (zero breakage to `CompanionInstaller`, `uninstall.sh`, existing Mi 10S user state, HyperOS 2–4, or native `mi_pay` / Xiaomi Pay) and preserve all existing Android 15+ / HyperOS 2–4 hooks:

1. **`WalletPowerHooks.hookHyperOs(loader)` (`xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/migration/WalletPowerHooks.kt`)**:
   - Keep `showQuickDrawWhenLocked(loader)` (works on API 33 + HyperOS 2–4) and keep `ShortCutActionsUtils#launchDefaultWallet()` hook (for HyperOS 2–4; install conditionally or treat missing method quietly when HyperOS 1.0 fallback attaches).
   - **Hook A — Key Delay / Dispatch Gate (`MiuiKeyShortcutManager#needDelayPowerKey()`)**:
     - `afterHookedMethod`: if `param.result != true && FeatureConfig.enabled(FeaturePolicy.WALLET)` and `getFunction("double_click_power_key") == "launch_QAW_wallet"`, set `param.result = true`.
     - Restores HyperOS 1.0's native Press-1 300ms screen-off delay, Press-2 `FLAG_CANCELED` handling, and dispatch to `mDoubleClickPowerRunnable`.
   - **Hook B — Action Dispatch (`ShortCutActionsUtils#triggerFunction(String, String, Bundle, boolean, String)`)**:
     - `beforeHookedMethod`: when `FeatureConfig.enabled(FeaturePolicy.WALLET)` and `param.args[0] == "launch_QAW_wallet"` (or `"google_pay"` if ever set), get `mContext`, wake screen if `!powerManager.isInteractive` (via `PowerManager#wakeUp(long, int, String)` with fallback to `wakeUp(long, String)` inside `runCatching`), invoke `openGoogleWallet(context, currentUser())`, and set `param.result = true`.
   - **Hook C — Screen-Off Rapid Double-Press Guard (`BaseMiuiPhoneWindowManager#interceptPowerKey(KeyEvent, boolean)`)**:
     - `afterHookedMethod`: ONLY when `param.args[1] == false` (`!isScreenOn`), `FeatureConfig.enabled(FeaturePolicy.WALLET)`, `event.action == KeyEvent.ACTION_DOWN`, `event.keyCode == KeyEvent.KEYCODE_POWER`, `mPressPowerKeyCount == 2`, and `mMiuiKeyShortcutManager.getFunction("double_click_power_key") == "launch_QAW_wallet"`, post `mDoubleClickPowerRunnable` onto `mHandler`.
     - Closes HyperOS 1.0's `!isScreenOn` drop without double-firing when `isScreenOn == true`.
2. **`WalletPowerHooks.hookSystemUi(loader)` (`WalletPowerHooks.kt`)**:
   - Keep `listenForShortcut()` unchanged; look up `CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected()` defensively so API 33/34 does not log spurious failure warnings.
3. **`WalletPowerHooks.showOverLockScreen()` & `WalletPreviewHooks.java` (Lock-Screen Polish)**:
   - Unregister the `ACTION_SCREEN_OFF` `BroadcastReceiver` on `Activity#onDestroy` (or via `ActivityLifecycleCallbacks`) to avoid `IntentReceiverLeaked`.
   - Reset `holding = false` when screen turns off so `ACTION_SCREEN_OFF` cleanly finishes QuickDraw even if an "Open Wallet" unlock prompt was abandoned.
4. **Optional Settings UI Polish (`PowerKeyWalletOption.kt` + scopes)** *(deferred/optional — not required for physical power double-press)*:
   - Support `com.miui.miinput` (`com.miui.miinput.gesture.GestureShortcutSettingsSelectActivity`, guarded by `title_key == "double_click_power_key"`) if desired to show Google Wallet inside HyperOS 1.0's native Gesture Shortcuts picker.
5. **Security & Test Hygiene**:
   - **Zero security weakening:** Launches only Google Wallet's official `PresentationModeActivity` (`QUICKDRAW`, `NO_HISTORY | EXCLUDE_FROM_RECENTS`), closes on `ACTION_SCREEN_OFF`, retains `WalletPreviewHooks`'s genuine `KeyguardManager.requestDismissKeyguard()` biometric/PIN verification, and leaves DroidGuard (`com.google.android.gms.unstable`) and NFC payment security untouched.
   - Replace the fabricated Wallet test in `tests/xgoogle/XGoogleFeatureTest.java:137-156` with real `WalletPowerPolicy` & routing contract tests.

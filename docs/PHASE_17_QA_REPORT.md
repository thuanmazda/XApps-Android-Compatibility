# PHASE 17 INDEPENDENT QA REPORT: XGOOGLE WALLET DOUBLE-PRESS POWER HOTFIX

**Project:** XApps Android 13 Compatibility Port (`XApps-Android-Compatibility`)  
**Branch:** `android13-port` (HEAD `c7b32a2` + Phase 16 hotfix working tree)  
**QA Role:** Agent E — Independent QA Engineer (read-only on production code; zero production source edits performed by QA)  
**Target Physical Device:** Xiaomi Mi 10S (`5e4b5f4d`, `thyme` / `M2102J2SC`)  
**Target ROM / Stack:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`), Android 13 (API 33), `arm64-v8a`, APatch `115404` (`0f3f42ba:APatch(FolkPatch)`), Zygisk Next `1.5.2 (864)`, LSPosed `v2.2.1 (7912)` API 102  
**APK Under Test:** Real R8-minified release build (`app/build/outputs/apk/mi10sAndroid13/release/app-mi10sAndroid13-release.apk`)  
**Overall Verdict:** **PASS — APPROVED FOR RELEASE / SIGN-OFF** (with non-destructive live exclusions and physical tap-to-pay/biometric checks documented truthfully in Section 6)

---

## 1. Executive Summary

Independent Phase 17 validation of `@fix-engineer`'s Phase 16 hotfix completed cleanly across all four verification gates:

1. **Independent Code Review (`git diff` across all 14 modified/added source & test files):**
   - Verified 100% signature alignment against live Mi 10S `miui-services.jar`, `services.jar`, and `framework.jar` bytecode documented in `docs/PHASE_14_ROOT_CAUSE_REPORT.md` (`MiuiKeyShortcutManager#needDelayPowerKey()`, 5-arg `ShortCutActionsUtils#triggerFunction(String, String, Bundle, boolean, String)`, `BaseMiuiPhoneWindowManager#interceptPowerKey(KeyEvent, boolean)`, superclass-walking `ModernReflect.findField`, `ActivityRecord#canShowWhenLocked()`, `ActivityRecord#canTurnScreenOn()`).
   - Verified duplicate-launch prevention (`WalletPowerPolicy.LaunchDebounce` + single 5-arg overload hook + `if (isScreenOn) return` fast-path), receiver leak cleanup (`WeakHashMap` + `Application.ActivityLifecycleCallbacks#onActivityDestroyed`), `WalletPreviewHooks` `holding` lifecycle reset on screen-off / `onStop` / `onDestroy`, safe `applyHyperOsWalletPower(false)` restore guard, `su -v`-first APatch detection, and API 35+ / ROM-absence guards.
   - Verified **zero** weakening of Android/Google Wallet security (`KeyguardManager#requestDismissKeyguard()` preserved, `QuickDraw` scoped strictly to `PresentationModeActivity` + `QUICKDRAW` action, `NO_HISTORY | EXCLUDE_FROM_RECENTS`, finishes on `ACTION_SCREEN_OFF`, `com.google.android.gms.unstable` DroidGuard untouched).
   - Verified **zero** edits to `xsecurity/`, `xnotify/`, `common/`, or `app/` production source code.
2. **Automated Verification Suite & R8 Release Build:**
   - `python tests/run_automated_tests.py`: **14/14 suites PASS** (including `XGoogleFeatureTest` 7/7 and `WalletPowerHotfixTest` 9/9 compiled against real `WalletPowerPolicy.java`).
   - `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew :app:assembleMi10sAndroid13Release`: **BUILD SUCCESSFUL in 4m 42s** (full R8 minification, resource shrinking, and `lintVitalMi10sAndroid13Release` passed with exit code `0`).
3. **Safe In-Place Deployment & Live Physical Mi 10S Validation (`5e4b5f4d`):**
   - Pre-hotfix APK backed up safely to `C:\Users\nmthu\.gemini\antigravity\brain\be84701a-e5b9-44d2-830c-e6461cddfa54\scratch\xapps-pre-hotfix-backup.apk` (`9,153,092` bytes, SHA-256 `3F96415473ED713361E320A0325FD502BD65C4F4C45EC3BFFE8040949935CFC1`).
   - Signing certificate SHA-256 verified **100% identical** (`eafa44fca6d0fe51d5ae13c76d33f40b54dadc30ae4eb6e403befe96e64a8391`) between installed backup APK and R8 release APK (`9,170,024` bytes, SHA-256 `23D36D4BE76C99B060E32808BEEBFAB67C1E79DD0152D637FE815C574199AFD4`).
   - Installed via safe in-place `adb install -r` (no uninstall; preserved `firstInstallTime=2026-11-24 17:13:05`, all LSPosed scopes, APatch root grant, and `feature_wallet=true`).
   - Full `adb reboot` confirmed all HyperOS 1.0 Wallet hooks loaded cleanly in `system_server`, `com.android.systemui`, and `com.google.android.apps.walletnfcrel` with **zero** warnings/errors and **zero** crashes/ANRs/receiver leaks.
   - Hardware power-button kernel input tests (`sendevent` on `/dev/input/event1` `qpnp_pon` `KEY_POWER = 116`) passed across single press (sleep/wake), lock-screen double press, screen-off double press, QuickDraw screen-off close, rapid cold-start double press after `am force-stop`, slow two-press rejection (>300ms), and temporary `double_click_power_key=none` suppression (restored cleanly afterward).

---

## 2. Phase 17 Validation Matrix

Classification key: `PASS` = verified with objective evidence; `FAIL` = defect reproduced; `BLOCKED` = environment prevented execution; `NOT TESTED` = not executed on that layer (reason and manual check documented).

| # | Validation Scenario | Automated / Code Audit | Live Physical Mi 10S (`5e4b5f4d`) | Final Verdict | Key Evidence Summary |
|---|---|---|---|---|---|
| 1 | **Single power press** | `PASS` (`WalletPowerHotfixTest` Cases 1 & 3) | `PASS` (Tests L1, L2, L4, L7) | **PASS** | Screen ON->OFF (`Dozing`, locked), Screen OFF->ON (`Awake`, lock screen), QuickDraw->OFF (finishes cleanly, absent on next wake), slow 634ms two-press -> 0 Wallet launches, 0 `IntentReceiverLeaked`. |
| 2 | **Double power press** | `PASS` (`WalletPowerHotfixTest` Cases 2, 6, 7) | `PASS` (Tests L3, L5, L6, Check 1) | **PASS** | Lock-screen (145ms), screen-off (290ms), and rapid post-force-stop screen-off (122ms) double presses each triggered **exact single** `START u0 {act=com.google.android.apps.wallet.main.QUICKDRAW cmp=com.google.android.apps.walletnfcrel/com.google.android.apps.wallet.pmode.PresentationModeActivity}` (`Displayed +195ms..+843ms`, `mResumed=true`, 0 duplicates). *(Unlocked screen-on test included in Section 6 manual checklist.)* |
| 3 | **Feature disabled** | `PASS` (`WalletPowerHotfixTest` Cases 4 & 9) | `PASS` (Test L8: `double_click_power_key=none`) / `NOT TESTED` (live UI toggle of `feature_wallet=false`) | **PASS** *(live setting + unit/code)* | Setting `double_click_power_key=none` live -> 181ms double press logged `Power button double tap gesture detected, none` with **0** Wallet launches; immediately restored `launch_QAW_wallet`. `FeatureConfig.enabled(WALLET) == false` gates all 5 hooks (verified by Case 4 + code audit; live UI toggle left for user in Section 6 to avoid altering live remote prefs while locked). |
| 4 | **Wallet unavailable** | `PASS` (`WalletPowerHotfixTest` Case 5 + code audit) | `NOT TESTED` *(non-destructive policy — did not uninstall/disable user's Google Wallet)* | **NOT TESTED (Live)** / **PASS (Automated & Code)** | `openGoogleWallet` verifies package install, `applicationInfo?.enabled != false`, `intent.resolveActivity(...) != null`, catches `Throwable`, resets `launchDebounce`, and returns `false` gracefully without crashing `system_server`. |
| 5 | **Lock screen** | `PASS` (`WalletPowerHotfixTest` Case 7 + `WalletPreviewHooks` audit) | `PASS` (Tests L3, L4, L5, L6, Check 1) | **PASS** *(launch/occlusion/auth-guard live; biometric/NFC tap manual)* | QuickDraw renders over secure lock screen (`mKeyguardOccluded=true`, `showing=true`, `mResumed=true`) while `KeyguardStateController` confirms `mSecure: true`, `mTrusted: false`, `mDebugUnlocked: false`, `isKeyguardGoingAway: false` (auth **not** bypassed). `WalletPreviewHooks` loaded in `walletnfcrel` preserving real `KeyguardManager.requestDismissKeyguard()`. Screen-off closes QuickDraw cleanly (`mKeyguardOccluded=false`). |
| 6 | **Reboot** | `PASS` (`WalletPowerHotfixTest` Case 9) | `PASS` (Full `adb reboot` post-install) | **PASS** | Post-reboot `sys.boot_completed=1`, zero dropbox crashes/ANRs, `double_click_power_key=launch_QAW_wallet`, `nfc_payment_default_component=com.google.android.gms/...TpHceService`, `feature_wallet=true`, `/data/adb/xgoogle_double_click_power_key=none`, and all LSPosed scopes preserved; all 6 `system_server` + SystemUI Wallet hooks reloaded cleanly. |
| 7 | **LSPosed restart / process reload** | `PASS` (`WalletPowerHotfixTest` Case 8) | `PASS` (Boot `lspd` restart + `am force-stop walletnfcrel` cold reload) | **PASS** | Reboot restarted `lspd` cleanly with all scoped packages re-hooked. `am force-stop com.google.android.apps.walletnfcrel` followed by screen-off double press cold-started `walletnfcrel` (PID `21896` -> `28116`); LSPosed cleanly re-injected `WalletPreviewHooks` + `WalletPowerHooks.showOverLockScreen()` on first launch (`+795ms`, 0 errors). |
| 8 | **Other XGoogle functions** | `PASS` (`XGoogleFeatureTest` 7/7, `Gcj02`, `HookValidationTest`, Phase 7/10/11 audits) | `PASS` (Post-reboot LSPosed log inspection) | **PASS** | Live LSPosed log confirms `AssistantKeepAliveHooks`, `GmsRegionRestrictionHooker` (3 hooks), `AssistantHooker` (voice-interaction + role), `HomeControlsHooks`, `XiaoAiNavRedirectHooks` (Circle to Search), `QuickShareTileHooks`, `PasskeyHooks` (API 33 skip), `LocationHooks`, `GoogleSettingsEntryHooks`, and `TimelineHooks` loaded cleanly; `com.google.android.gms.unstable` (DroidGuard) untouched. |
| 9 | **XSecurity** | `PASS` (`XSecurityFeatureTest` + 0 files modified in `xsecurity/`) | `PASS` (Post-reboot LSPosed log inspection) | **PASS** | Live LSPosed log confirms `system_server` (`settings`, `Core Patch downgrade`, `flag secure` 5 groups), `com.android.phone` (VoLTE/VoWiFi), `SystemUI` (Clock seconds), `com.android.mms` (4 verified-code paths), `com.miui.guardprovider` (app list upload off), and `com.miui.securitycenter` (15 hooks: screen time, battery health/%, permission wait, per-app network, charge protection, data usage, video toolbox, theatre/3D, frame insertion/hw, MEMC, AI picture/enhance, video processing) all ready; 0 crashes, 0 new warnings vs baseline. |
| 10 | **XNotify** | `PASS` (`XNotifyFeatureTest`, `ReceiveScreenBindingTest`, 0 files modified in `xnotify/`) | `PASS` (Post-reboot LSPosed log inspection) | **PASS** | Live LSPosed log confirms `XNotify` loaded in `com.android.systemui` (`Message count pill: default colours`) and `com.milink.service` with zero crashes and unchanged pre-existing HyperOS 1.0 graceful fallback behavior. |

---

## 3. Independent Code Review Findings

All 14 modified/created source and test files from Phase 16 were audited line-by-line against live Mi 10S ROM bytecode (`docs/PHASE_14_ROOT_CAUSE_REPORT.md`) and configuration requirements (`docs/PHASE_15_HOOK_CONFIGURATION_REPORT.md`):

- **Exact Runtime Bindings Verified:**
  - `MiuiKeyShortcutManager#needDelayPowerKey()` & `#getFunction(String)` (`WalletPowerHooks.kt:264-287`): exact match; preserves stock `true` returns (`mi_pay`, `au_pay`, `google_pay`) via early `if (stockResult) return`.
  - `ShortCutActionsUtils#triggerFunction(String, String, Bundle, boolean, String)` (`WalletPowerHooks.kt:291-336`): hooks the 5-arg overload once (covers 4-arg callers without double-firing), enforces `launchDebounce.tryAcquire(...)`, wakes screen only when `!powerManager.isInteractive` with 3-arg/2-arg `PowerManager#wakeUp` `recoverCatching`, checks Wallet enablement & `resolveActivity`, resets debounce on failure, and returns `Boolean` cleanly.
  - `BaseMiuiPhoneWindowManager#interceptPowerKey(KeyEvent, boolean)` (`WalletPowerHooks.kt:339-392`): fast-path `if (isScreenOn) return` guarantees zero double-posting during screen-on flows; `ModernReflect.findField` walks superclasses safely; guarded by `WalletPowerPolicy.shouldHandleScreenOffDoublePress`.
  - `ActivityRecord#canShowWhenLocked()` & `#canTurnScreenOn()` (`WalletPowerHooks.kt:199-229`): isolated `runCatching` blocks; strictly limited via `isAllowedQuickDrawRecord` (`name.packageName == WALLET_PACKAGE` + `shouldAllowLockScreenQuickDraw` on `PresentationModeActivity` + `QUICKDRAW` + `FeatureConfig.enabled(WALLET)`).
  - `WalletPowerHooks.showOverLockScreen()` (`WalletPowerHooks.kt:68-112`) & `WalletPreviewHooks.java:16-116`: deduplicated per-`Activity` `ACTION_SCREEN_OFF` receiver unregistered both on receipt and via `Application.ActivityLifecycleCallbacks#onActivityDestroyed`; `holding` cleared on `onScreenOff()`, `onStop()` (when screen off), and `onDestroy()`; genuine `KeyguardManager#requestDismissKeyguard()` preserved untouched.
  - `CompanionInstaller.java:58-119`, `module/status.sh:19-36`, `module/boot-completed.sh:31-38`: `su -v`-first APatch detection verified live (`su -c 'su -v'` -> `0f3f42ba:APatch(FolkPatch)`); `applyHyperOsWalletPower(false)` guards restore on `cur == launch_QAW_wallet`; `cmd role get-role-holders` guarded on `SDK >= 34`.
  - `SettingsConnection.java:94-147`, `MainActivity.kt:79-81,112-153,193-262,404-432`: `requestFeatureScopes` ordered strictly after `saveSetting` / `installCompanion` commits; `scope_asked` no longer permanently suppresses missing `walletnfcrel`; parasitic LSPosed (`org.lsposed.manager` absent) handled cleanly with `err_lsposed_parasitic`.
  - `PowerKeyWalletOption.kt:21-26`: quietly skips missing HyperOS 2+ `DoubleClickPowerKeySettingsActivity` via `findClassIfExists` without hooking obfuscated `com.miui.miinput` classes.
- **R8 Minification Hygiene:** Zero reflective lookups against internal XApps classes; all hooks survived `:app:minifyMi10sAndroid13ReleaseWithR8` cleanly and executed live on Mi 10S.
- **Defects Requiring Fix Round-Trip:** **None (0 blocking defects).**
- **Non-Blocking Observations:**
  1. `xgoogle/src/main/assets/xapps-module.zip` (bundled in-app companion zip) was not rebuilt during Phase 16 (not required for Wallet double-press and `/data/adb/modules/xapps` is not installed on Mi 10S; should be repackaged whenever a full companion release zip is cut).
  2. On Mi 10S hardware, Press-1 `ACTION_DOWN` from `Dozing` wakes `InputDispatcher` fast enough that even with 0us gap between `sendevent` invocations (`122ms` total interval), Press-2 arrived with `isScreenOn=true`. Thus live double-press exercised the primary HyperOS 1.0 path (`needDelayPowerKey` + `triggerFunction` + `canShowWhenLocked`/`canTurnScreenOn`); Hook C (`!isScreenOn` guard) is verified installed cleanly in `system_server` and covered by `WalletPowerHotfixTest` Case 7.

---

## 4. Build, Automated Test, & Artifact Integrity Evidence

### 4.1 Automated Test Suite (`python tests/run_automated_tests.py`)
```text
[TEST 1/5]  XML permissions & sysconfig validation (10 files): PASS
[TEST 2/5]  Release ZIP & APK integrity: PASS
[TEST 3/5]  ReceiveScreenBindingTest: PASS
[TEST 4/5]  Gcj02 & WgsRegions coordinate tests: PASS
[TEST 5/5]  Root module shell scripts (12 scripts): PASS
[TEST 6/7]  Android 13 SDK gates & Passkey runtime guards: PASS
[TEST 7/7]  Phase 2 HookValidationTest: PASS
[TEST 8/8]  Phase 3 XGoogleFeatureTest (7/7) + Phase 16 WalletPowerHotfixTest (9/9): PASS
[TEST 9/10] Phase 4 XSecurityFeatureTest: PASS
[TEST 10/10] Phase 5 XNotifyFeatureTest: PASS
[TEST 11/11] Phase 7 Static, Crash, & Regression Audit: PASS
[TEST 12/13] Phase 9 Root Module Integrity & Security Audit: PASS
[TEST 13/14] Phase 10 Multi-ROM Compatibility Architecture Tests: PASS
[TEST 14/14] Phase 11 Cross-Version Compatibility Testing: PASS
==================================================
ALL TESTS PASSED SUCCESSFULLY. (exit code 0)
```

### 4.2 R8 Release Build & Signing Verification
- **Command:** `$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew :app:assembleMi10sAndroid13Release`
- **Result:** `BUILD SUCCESSFUL in 4m 42s` (`200 actionable tasks: 26 executed, 174 up-to-date`, exit code `0`, including `minifyMi10sAndroid13ReleaseWithR8` and `lintVitalMi10sAndroid13Release`).
- **Pre-Hotfix Backup APK:** `C:\Users\nmthu\.gemini\antigravity\brain\be84701a-e5b9-44d2-830c-e6461cddfa54\scratch\xapps-pre-hotfix-backup.apk`
  - Size: `9,153,092` bytes | SHA-256: `3F96415473ED713361E320A0325FD502BD65C4F4C45EC3BFFE8040949935CFC1`
  - Signer #1 SHA-256: `eafa44fca6d0fe51d5ae13c76d33f40b54dadc30ae4eb6e403befe96e64a8391`
- **Built R8 Release APK:** `app/build/outputs/apk/mi10sAndroid13/release/app-mi10sAndroid13-release.apk`
  - Size: `9,170,024` bytes | SHA-256: `23D36D4BE76C99B060E32808BEEBFAB67C1E79DD0152D637FE815C574199AFD4`
  - Signer #1 SHA-256: `eafa44fca6d0fe51d5ae13c76d33f40b54dadc30ae4eb6e403befe96e64a8391` (**100% MATCH**)
- **Install:** `adb -s 5e4b5f4d install -r app-mi10sAndroid13-release.apk` -> `Performing Streamed Install` -> `Success` (in-place update; `firstInstallTime=2026-11-24 17:13:05` preserved, `lastUpdateTime=2026-11-30 11:05:27`).

---

## 5. Sanitized Live Mi 10S Evidence & Log Excerpts

*(No screenshots, payment details, card numbers, or credentials were collected.)*

### 5.1 Post-Reboot LSPosed Hook Load (`/data/adb/lspd/log/modules_2026-11-30T11:06:11.522541.log`)
```text
[ 2026-11-30T11:06:32.329 ] (system) [WalletPowerHooks] Tap-to-pay screen may show over the HyperOS lock screen
[ 2026-11-30T11:06:32.330 ] (system) [WalletPowerHooks] Tap-to-pay screen may turn screen on over lock screen
[ 2026-11-30T11:06:32.331 ] (system) [WalletPowerHooks] HyperOS 2+ launchDefaultWallet unavailable on this ROM; using triggerFunction route
[ 2026-11-30T11:06:32.333 ] (system) [WalletPowerHooks] Installed HyperOS 1.0 double-press power key delay gate
[ 2026-11-30T11:06:32.336 ] (system) [WalletPowerHooks] Installed HyperOS 1.0 triggerFunction route to Google Wallet
[ 2026-11-30T11:06:32.339 ] (system) [WalletPowerHooks] Installed HyperOS 1.0 screen-off power double-press guard
[ 2026-11-30T11:06:50.864 ] (com.android.systemui) [WalletPowerHooks] SystemUI wallet gesture hook skipped on API 33 (API 35+ only)
[ 2026-11-30T11:09:37.645 ] (com.google.android.apps.walletnfcrel) WALLET Open Wallet asks for the lock on the tap-to-pay screen
[ 2026-11-30T11:09:37.688 ] (com.google.android.apps.walletnfcrel) [WalletPowerHooks] Tap-to-pay screen shows over the lock screen
[ 2026-11-30T11:11:21.720 ] (com.google.android.apps.walletnfcrel) WALLET Open Wallet asks for the lock on the tap-to-pay screen
[ 2026-11-30T11:11:21.763 ] (com.google.android.apps.walletnfcrel) [WalletPowerHooks] Tap-to-pay screen shows over the lock screen
```
- Wallet/Power warnings or errors in LSPosed log: **NONE**.
- `FATAL EXCEPTION`, `ANR in`, `IntentReceiverLeaked` in `logcat`, and `crash`/`anr` in `dumpsys dropbox` since reboot: **NONE**.

### 5.2 Live Hardware Power-Key Test Logs (`/dev/input/event1` `qpnp_pon` `KEY_POWER = 116`)
- **Test L3 — Double Press on Lock Screen (Screen ON, 145ms interval):**
```text
11-30 11:09:37.272  2449  3423 W MiuiInputKeyEventLog: Power button double tap gesture detected, launch_QAW_wallet. Interval=145ms
11-30 11:09:37.274  2449  3233 I ActivityTaskManager: START u0 {act=com.google.android.apps.wallet.main.QUICKDRAW flg=0x54800000 cmp=com.google.android.apps.walletnfcrel/com.google.android.apps.wallet.pmode.PresentationModeActivity} from uid 1000 from pid 2449 callingPackage android
11-30 11:09:37.928  3854  3854 W RecentsImpl: onResumed className=com.google.android.apps.wallet.pmode.PresentationModeActivity ... isKeyguardLocked=true
11-30 11:09:38.142  2449  3232 I ActivityTaskManager: Displayed com.google.android.apps.walletnfcrel/com.google.android.apps.wallet.pmode.PresentationModeActivity: +843ms
Post-L3 dumpsys: mWakefulness=Awake | mKeyguardOccluded=true | showing=true | PresentationModeActivity mResumed=true
```
- **Test L5 — Double Press from Screen OFF (`mWakefulness=Dozing`, 290ms interval):**
```text
11-30 11:10:22.931  2449  3423 W MiuiInputKeyEventLog: keyCode:26 down:true  ... isScreenOn:false keyguardActive:true
11-30 11:10:23.220  2449  3423 W MiuiInputKeyEventLog: keyCode:26 down:true  ... isScreenOn:true  keyguardActive:true
11-30 11:10:23.221  2449  3423 W MiuiInputKeyEventLog: Power button double tap gesture detected, launch_QAW_wallet. Interval=290ms
11-30 11:10:23.226  2449  3233 I ActivityTaskManager: START u0 {act=com.google.android.apps.wallet.main.QUICKDRAW flg=0x54800000 cmp=com.google.android.apps.walletnfcrel/com.google.android.apps.wallet.pmode.PresentationModeActivity}
11-30 11:10:23.438  2449  3232 I ActivityTaskManager: Displayed com.google.android.apps.walletnfcrel/com.google.android.apps.wallet.pmode.PresentationModeActivity: +195ms
START count: 1 | Post-close single press: mWakefulness=Dozing, mKeyguardOccluded=false, showing=true
```
- **Check 1 — Cold Restart after `am force-stop com.google.android.apps.walletnfcrel` + Lock-Screen Security State (122ms interval):**
```text
11-30 11:11:21.189  2449  3423 W MiuiInputKeyEventLog: Power button double tap gesture detected, launch_QAW_wallet. Interval=122ms
11-30 11:11:21.304  2449  3233 I ActivityTaskManager: START u0 {act=com.google.android.apps.wallet.main.QUICKDRAW flg=0x54800000 cmp=com.google.android.apps.walletnfcrel/com.google.android.apps.wallet.pmode.PresentationModeActivity}
11-30 11:11:22.106  2449  3232 I ActivityTaskManager: Displayed com.google.android.apps.walletnfcrel/com.google.android.apps.wallet.pmode.PresentationModeActivity: +795ms
KeyguardStateController: mSecure: true | mTrustManaged: false | mTrusted: false | mDebugUnlocked: false | isKeyguardGoingAway: false
Post-close single press: mWakefulness=Dozing | mKeyguardOccluded=false | showing=true
```
- **Test L7 — Two Slow Power Presses (634ms interval > 300ms):**
  - `START PresentationModeActivity` count: **`0`**. Screen toggled wake->sleep normally (`mWakefulness=Dozing`, `mKeyguardOccluded=false`).
- **Test L8 — Temporary `double_click_power_key=none` (181ms interval) & Clean Restore:**
  - `Power button double tap gesture detected, none. Interval=181ms` -> `START PresentationModeActivity` count: **`0`**.
  - Restored final device state verified:
    - `double_click_power_key = launch_QAW_wallet`
    - `nfc_payment_default_component = com.google.android.gms/com.google.android.gms.tapandpay.hce.service.TpHceService`
    - `xgoogle_ui.xml`: `<boolean name="feature_wallet" value="true" />`
    - `/data/adb/xgoogle_double_click_power_key = none`
    - `mWakefulness=Dozing`, `mKeyguardOccluded=false`, `showing=true`

---

## 6. Manual Physical User Validation Checklist

Items that intentionally require the device owner's physical interaction (never automated or bypassed by QA):

- [ ] **Physical unlocked double-press:** Unlock the Mi 10S to the home screen and double-press the physical power button (<300ms) -> confirm Google Wallet QuickDraw opens directly without turning off the screen.
- [ ] **Lock-screen biometric/PIN verification & "Open Wallet":** From lock screen or screen-off, double-press power -> confirm Google Wallet QuickDraw appears and prompts for fingerprint/PIN verification before enabling tap-to-pay or tapping **"Open Wallet"** (and confirm pressing power off mid-prompt closes QuickDraw cleanly).
- [ ] **Physical NFC tap-to-pay transaction:** Confirm contactless NFC payment succeeds at a real terminal after biometric/PIN unlock (verifying Play Integrity / GMS HCE `TpHceService` end-to-end).
- [ ] **In-app feature toggle round-trip (`feature_wallet` OFF -> ON):** Open XApps -> XGoogle -> Lock screen shortcuts -> toggle **Google Wallet** OFF -> confirm `double_click_power_key` restores to previous value (`none`) and double-pressing power no longer launches Wallet -> toggle **Google Wallet** back ON -> confirm `launch_QAW_wallet` is re-applied and double-pressing power works again.
- [ ] **Optional destructive test (only if desired):** Temporarily disable Google Wallet in Android Settings -> double-press power -> confirm no crash/ANR and graceful no-op -> re-enable Google Wallet and confirm XApps re-prompts for `walletnfcrel` scope if dropped.

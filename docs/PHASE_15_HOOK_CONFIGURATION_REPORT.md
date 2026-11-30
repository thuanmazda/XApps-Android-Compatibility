# PHASE 15 REPORT: XGOOGLE WALLET HOOK & CONFIGURATION VERIFICATION

**Project:** XApps Android 13 Compatibility Port — XGoogle Wallet Double-Press Power Hotfix  
**Target Device:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`, ADB serial `5e4b5f4d`)  
**Target ROM:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM` / `OS1.0.4.0.TGACNXM`) — Android 13 / API 33  
**Runtime Stack:** APatch (`115404`, `FolkPatch`) + Zygisk Next `1.5.2 (864)` + LSPosed `v2.2.1 (7912)` (API 102)  
**Active Git Branch:** `android13-port` (HEAD `c7b32a2`, upstream `upstream/main` `e68b002`)  
**Execution Policy:** Strictly read-only device verification; no source-code edits, no security bypasses, no credential/payment data collected.

---

## Executive Summary

Phase 15 audited every Xposed/LSPosed hook target, package scope, manifest declaration, feature switch, Wallet/NFC resolution flow, reinstall scope-retention path, signing certificate, and APatch/root-module persistence mechanism across the repository and directly on the live Xiaomi Mi 10S (`5e4b5f4d`).

**Key Conclusions:**
1. **LSPosed activation, Wallet switch state, NFC default payment, and Wallet app hooks are already healthy on the live Mi 10S.** None of `FeaturePolicy`, `FeatureConfig`, `SystemCompatibility`, `FeatureCapabilityRegistry`, `<queries>`, or `WalletPayment` block Google Wallet on Android 13 / HyperOS 1.0.
2. **The double-press power failure is caused by upstream Android 15 / HyperOS 2–4 hook targets and settings-key assumptions** that do not exist on Android 13 / HyperOS 1.0 (`ShortCutActionsUtils#launchDefaultWallet()`, `CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected()`, `MiuiKeyShortcutManager#needDelayPowerKey()` rejecting `"launch_QAW_wallet"`, and `PowerKeyWalletOption` targeting `com.miui.securitycore` instead of `com.miui.miinput`).
3. **In-place APK update is 100% signature-compatible**: the installed `io.github.leekin2.xapps` APK, local `XApps-1.0.6-thyme-a13.apk`, local debug APK, and `~/.android/debug.keystore` share the exact same signing certificate SHA-256 (`eafa44fca6d0fe51d5ae13c76d33f40b54dadc30ae4eb6e403befe96e64a8391`). Upgrading in place via `adb install -r` will preserve user data, LSPosed scopes, and remote preferences.
4. **Configuration & operational hardening gaps were identified** in reinstall scope-retention (`com.google.android.apps.walletnfcrel`), parasitic LSPosed 2.x manager launch (`org.lsposed.manager` absent), APatch vs stale KernelSU binary detection (`CompanionInstaller.java:63-66` & `module/status.sh:20`), `boot-completed.sh:32` (`cmd role get-role-holders` unsupported on API 33), `applyHyperOsWalletPower(false)` unconditional restore, `<queries>` omissions (`com.miui.miinput`, `com.milink.service`), and stale `xgoogle/src/main/assets/xapps-module.zip`.

---

## 1. Actual Hook Targets on Android 13 / HyperOS 1.0 (Zero Android 15 / HyperOS 2–3 Assumptions)

All framework, SystemUI, Settings, and Wallet targets were verified against live Mi 10S `miui-services.jar`, `services.jar`, `MiuiSystemUI.apk`, `MiuiInputSettings_MIUI15.apk`, `SecurityCoreAdd.apk`, `Wallet` (`v26.44.1009480308`), and `/data/adb/lspd/log/modules_*.log` (synthesizing Phase 14 findings from Source Code Audit, HyperOS Bytecode Analysis, and Live LSPosed Audit).

| Hook Area | Upstream Assumption (HyperOS 2–4 / API 35+) | Verified Android 13 / HyperOS 1.0 Target (`V816.0.4.0.TGACNXM`) | Live Mi 10S Status | Phase 16 Required Action |
|---|---|---|---|---|
| **Power double-press gate** (`system_server`) | `PowerKeyRule` / `SingleKeyGestureDetector` recognizes `launch_QAW_wallet` | `com.android.server.policy.MiuiKeyShortcutManager#needDelayPowerKey()Z` (hardcoded to `"mi_pay"`, `"au_pay"`, `"google_pay"` only) | **REJECTS `launch_QAW_wallet`** — `interceptPowerKey` falls through silently | Hook `MiuiKeyShortcutManager#needDelayPowerKey()` (after): return `true` when `WALLET` enabled and `getFunction("double_click_power_key") == "launch_QAW_wallet"` |
| **Power double-press dispatch** (`system_server`) | `com.miui.server.input.util.ShortCutActionsUtils#launchDefaultWallet()` (`WalletPowerHooks.kt:110-121`) | **Method absent.** `BaseMiuiPhoneWindowManager#lambda$new$1()` calls 4-arg `ShortCutActionsUtils#triggerFunction(...)` -> delegates to 5-arg `triggerFunction(String, String, Bundle, boolean, String)Z` | **FAILS**: `NoSuchMethodException: ShortCutActionsUtils#launchDefaultWallet()` | Keep `launchDefaultWallet()` for HyperOS 2–4; add hook on 5-arg `ShortCutActionsUtils#triggerFunction(...)` when `function == "launch_QAW_wallet"` (or `"google_pay"`) & `WALLET` enabled |
| **Screen-off rapid double-press** (`system_server`) | Handled by HyperOS 2+ `PowerKeyRule` | `BaseMiuiPhoneWindowManager#interceptPowerKey(KeyEvent, boolean)` drops `mDoubleClickPowerRunnable` when `!isScreenOn` (`interceptWhenScreenOff = true`) | **DROPS** rapid double-press from deep sleep/AOD | Guarded `afterHookedMethod` on `BaseMiuiPhoneWindowManager#interceptPowerKey(KeyEvent, boolean)` for `!isScreenOn`, `ACTION_DOWN`, `KEYCODE_POWER`, `mPressPowerKeyCount == 2`, `fn == "launch_QAW_wallet"`, `WALLET` enabled + wake screen cleanly |
| **SystemUI wallet gesture** (`com.android.systemui`) | `CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected()` (`WalletPowerHooks.kt:154-165`) | Class exists (`onCameraLaunchGestureDetected(I)`, `onEmergencyActionLaunchGestureDetected()`), **method absent** on API 33 | **FAILS**: `NoSuchMethodException` on every SystemUI start | Keep for API 35+; gate on `Build.VERSION.SDK_INT >= 35` or `findMethodIfExists` so API 33 logs cleanly without warning |
| **SystemUI corner shortcut receiver** (`com.android.systemui`) | `WalletPowerHooks.listenForShortcut()` (`SHOW_WALLET` broadcast, `Context.RECEIVER_EXPORTED`) | API 33 supports `Context.RECEIVER_EXPORTED`; runs prior to `CentralSurfacesCommandQueueCallbacks` lookup | **ACTIVE** | Keep unchanged |
| **Lock-screen window visibility** (`system_server`) | `com.android.server.wm.ActivityRecord#canShowWhenLocked()` (`WalletPowerHooks.kt:86-105`) | Present in API 33 `services.jar`; `mActivityComponent` & `intent` fields match; overrides `MIUIOP(10020)` strictly for `PresentationModeActivity` + `QUICKDRAW` | **ACTIVE** (logged `Tap-to-pay screen may show over the HyperOS lock screen`) | Keep; also verify/hook `canTurnScreenOn()` if needed for screen-off wake |
| **Wallet lock-screen & auth prompt** (`com.google.android.apps.walletnfcrel`) | `WalletPowerHooks.showOverLockScreen()` (`Instrumentation#callActivityOnCreate`) + `WalletPreviewHooks` (`KeyguardManager#requestDismissKeyguard`, `Activity#startActivity`/`finish`/`finishAndRemoveTask`) | All AOSP methods present on API 33; `PresentationModeActivity` + `QUICKDRAW` verified in Wallet `v26.44.1009480308` | **ACTIVE** (both hooks logged success in `modules_*.log`) | Keep real biometric/PIN verification intact; fix `ACTION_SCREEN_OFF` receiver leak & reset `holding` on screen-off |
| **HyperOS Settings picker option** (Secondary UI) | `com.miui.securitycore` / `com.miui.miinput.gesture.powerkey.DoubleClickPowerKeySettingsActivity` (`PowerKeyWalletOption.kt:16-17`) | Absent in `SecurityCoreAdd.apk`. HyperOS 1.0 hosts double-press UI in **`com.miui.miinput`** (`/product/app/MiuiInputSettings_MIUI15/MiuiInputSettings_MIUI15.apk`, `GestureShortcutSettingsSelectActivity`, `title_key = "double_click_power_key"`) | **FAILS**: `ClassNotFoundException` in `com.miui.securitycore.remote` | Optional/secondary polish only (core power double-press works without Settings UI picker); if implemented, requires scoping `com.miui.miinput` + `<queries>` |

---

## 2. Hook Process & Package Scope Verification

### 2.1 Xposed Metadata & Manifest Audit
- **`app/src/main/resources/META-INF/xposed/module.prop`**: `minApiVersion=102`, `targetApiVersion=102`, `staticScope=false`, `exceptionMode=protective`, `autoHotReload=false`.
  - Matches live LSPosed `v2.2.1 (7912)` API 102. *(Documentation erratum: `docs/DEVICE_BASELINE.md:101` incorrectly states LSPosed v1.9.2 provides API 102; v1.9.2 is legacy API 93, while API 102 requires LSPosed 2.x as correctly stated in `module/customize.sh:15`.)*
- **`app/src/main/resources/META-INF/xposed/java_init.list`**: `io.github.leekin2.xapps.XAppsModule` (delegates to `XGoogleModule`, `XSecurityModule`, `XNotifyModule` per `Parts.GROUP = "xapps"` remote prefs, all default `true`).
- **`app/src/main/AndroidManifest.xml`**: Declares libxposed API 102 `XposedProvider` (`authorities="io.github.leekin2.xapps.XposedService"`, `android:exported="true"`), `MainActivity` (`MODULE_SETTINGS`), and `Launcher` alias (`LAUNCHER`).
- **`xgoogle/src/main/AndroidManifest.xml`**:
  - Signature permission `io.github.leekin2.xgoogle.permission.SHOW_ASSISTANT` (`protectionLevel="signature"`), also guarding `SHOW_WALLET` in `WalletPowerHooks.kt:146`.
  - `KeyguardLaunchActivity` (`exported="true"`, `showWhenLocked="true"`, `excludeFromRecents="true"`, `noHistory="true"`, `taskAffinity=""`, intent-filter `VIEW` `xgoogle://keyguard`).
  - `<queries>` (L7–32) covers `com.google.android.apps.walletnfcrel` (L13), `com.google.android.gms` (L16), `com.android.systemui` (L17), `com.android.settings` (L11), `com.miui.securitycore` (L21), `com.miui.aod` (L20), `org.lsposed.manager` (L22), and `<intent><action android:name="android.nfc.cardemulation.action.HOST_APDU_SERVICE" /></intent>` (L31).
  - **`<queries>` gaps found**:
    1. `com.miui.miinput` is **absent** (required if HyperOS 1.0 Settings picker scope is added to `FeatureScopes.WALLET` and checked via `PackageManager.getPackageInfo/getApplicationInfo`).
    2. `com.milink.service` is **absent** across all module manifests (`app/`, `xgoogle/`, `xsecurity/`, `xnotify/`), despite being listed in `scope.list:18` and queried by `MainActivity.requestMissingScope()` (`MainActivity.kt:113`).

### 2.2 Declared vs. Required vs. Live Mi 10S LSPosed Scope
Read-only extraction of `io.github.leekin2.xapps` rows from `/data/adb/lspd/config/modules_config.db` (and `-wal`, which contained `module_configs` updates only and zero scope changes) cross-verified against `/data/adb/lspd/log/modules_*.log` confirms **24 packages** currently active in XApps' LSPosed scope on Mi 10S (`5e4b5f4d`):

| Scope Package | In `scope.list`? | In `FeatureScopes.WALLET`? | Live Mi 10S DB & Logs | Role / Notes |
|---|---|---|---|---|
| **`system`** (`system_server`) | Yes | **Yes** | **ACTIVE** | Core HyperOS power-key & `ActivityRecord#canShowWhenLocked` hooks |
| **`com.android.systemui`** | Yes | **Yes** | **ACTIVE** | `SHOW_WALLET` receiver & API 35+ gesture callback |
| **`com.google.android.apps.walletnfcrel`** | No (on-demand) | **Yes** | **ACTIVE** | `WalletPreviewHooks` & `WalletPowerHooks.showOverLockScreen()` — both loaded cleanly |
| **`com.miui.securitycore`** | Yes | **Yes** | **ACTIVE** (`:remote`) | HyperOS 2–4 power-key picker only; throws `ClassNotFoundException` on HyperOS 1.0 |
| **`com.miui.miinput`** | **No** | **No** | **NOT SCOPED** | HyperOS 1.0 actual double-press picker (`MiuiInputSettings_MIUI15.apk`); only needed if `PowerKeyWalletOption` is ported to HyperOS 1.0 |
| `com.miui.tsmclient` | No | No | NOT SCOPED | Xiaomi Pay / Mi Wallet; not needed (power double-press is intercepted in `system_server`) |
| `com.android.settings` | Yes | No | ACTIVE | Google Settings entry & XSecurity |
| `com.android.camera` | Yes | No | ACTIVE | Camera Lens |
| `com.google.android.googlequicksearchbox` | Yes | No | ACTIVE | Google App / Assistant / Lens |
| `com.miui.voiceassist` | Yes | No | ACTIVE | XiaoAI nav redirect |
| `com.miui.aod` | Yes | No | ACTIVE | Lock-screen shortcuts whitelist (`xgoogle_wallet`) |
| `com.miui.securitycenter`, `com.miui.powerkeeper`, `com.android.updater`, `com.android.thememanager`, `com.miui.guardprovider`, `com.android.phone`, `com.android.mms`, `com.xiaomi.finddevice`, `com.milink.service` | Yes | No | ACTIVE (all 9) | XSecurity / XNotify scopes |
| `com.google.android.apps.photos`, `com.google.android.apps.maps` | Yes (optional) | No | ACTIVE (both) | Optional XGoogle features |
| `com.google.android.gms`, `com.google.android.gsf` | No (on-demand) | No | ACTIVE (both) | Ticked because user enabled `timeline=true` |
| `com.miui.systemAdSolution`, `com.mobiletools.systemhelper` | No (XSecurity) | No | ACTIVE (both) | XSecurity scopes |
| `com.xiaomi.joyose`, `com.xiaomi.scanner` | Yes | No | Not ticked | Optional / unused by Wallet |

### 2.3 Observed Play Integrity / GMS Dynamite Side-Effect (Non-Wallet-Blocking, Security Note)
Because the user has `feature_timeline=true` (so `com.google.android.gms` is in LSPosed scope):
- Live logs show `(com.google.android.apps.walletnfcrel) TIMELINE com.google.android.gms: US carrier reported through 21 method(s)` because Google Wallet dynamically loads GMS Dynamite (`com.google.android.gms`) inside Wallet's process, triggering `XGoogleModule.java:44-45` (`TimelineHooks.handles("com.google.android.gms")`).
- `XGoogleModule.onModuleLoaded()` also runs inside `com.google.android.gms.unstable` (DroidGuard) before `XGoogleModule.onPackageReady()` returns early at line 39 (`if (TimelineHooks.INTEGRITY_PROCESS.equals(processName)) return;`).
- XApps UI already warns users (`strings.xml:52`) that enabling Timeline hooks Play services and may affect Play Integrity; Wallet's own switch deliberately keeps `com.google.android.gms` out of `FeatureScopes.WALLET` (`FeatureScopes.java:7-9`).

---

## 3. XGoogle Wallet Feature Switch Application & Disable Behavior

### 3.1 Preference Gates & Defaults Audit
- **`FeaturePolicy.java:7, 16-21`**: `WALLET = "wallet"`, `defaultValue("wallet") == false` (opt-in), `effective("wallet", requested, companionReady) == requested` (NOT gated on companion root module readiness).
- **`FeatureConfig.java:7-17`**: Reads LSPosed remote preferences group `"xgoogle"` (fallback `"coogle"`).
- **`SystemCompatibility.java:7-20`**: `isSupported()` checks `ro.mi.os.version.name` non-empty. On live Mi 10S (`ro.mi.os.version.name=OS1.0`), returns `true`.
- **`FeatureCapabilityRegistry.java`**: Does not register `xgoogle.wallet` and is not queried by XGoogle hooks or UI.
- **Live Mi 10S verification**: `/data/data/io.github.leekin2.xapps/shared_prefs/xgoogle_ui.xml` confirms `<boolean name="feature_wallet" value="true" />`; `/data/adb/lspd/config/modules_config.db` contains `xgoogle` -> `wallet`; and `WalletPreviewHooks` / `WalletPowerHooks.showOverLockScreen()` both passed `FeatureConfig.enabled(FeaturePolicy.WALLET)` inside `com.google.android.apps.walletnfcrel`.

### 3.2 Toggle-On & Toggle-Off Flow Defects Found
1. **Async race between scope request and root/payment setup (`xgoogle/.../MainActivity.kt:161-177`)**:
   - `changeSetting("wallet", true)` dispatches `saveSetting()` asynchronously on `worker` (which runs `WalletPayment.ensureGoogle()` and `CompanionInstaller.applyHyperOsWalletPower(true)` via `RootShell.run`), and **immediately** invokes `SettingsConnection.requestScopes(this, key, ...)` on the main thread before `saveSetting()` completes. If root or NFC setup fails and the switch is not saved, LSPosed scope is still requested.
2. **Unconditional overwrite when disabling Wallet (`xgoogle/.../CompanionInstaller.java:86-87`)**:
   - `applyHyperOsWalletPower(false)` reads `/data/adb/xgoogle_double_click_power_key` (default `none`) and unconditionally executes `settings put system double_click_power_key "$prev" && rm -f "$saved"`, even if the user had manually changed `double_click_power_key` in HyperOS Settings (e.g., to `launch_camera`) after enabling Wallet. By contrast, `module/uninstall.sh:15` properly guards restoration on `[ "$(settings get system double_click_power_key)" = launch_QAW_wallet ]`.
3. **Restart behavior mismatch (`MainActivity.kt:36-37, 219-221` vs `MigrationEntry.kt:13`)**:
   - `MigrationEntry.kt:13` comments *"Wallet hooks check the switch on every press, so turning it on needs no restart"*. While `system_server` and `SystemUI` hooks do install unconditionally and check `FeatureConfig.enabled(WALLET)` per press, **`WalletPreviewHooks.install()` (`WalletPreviewHooks.java:20`) and `WalletPowerHooks.hookPackage()` (`MigrationEntry.kt:36-38`) check `FeatureConfig.enabled(WALLET)` only once at Wallet app process creation**. `MainActivity.kt:36-37` correctly keeps `WALLET` out of `liveKeys` so toggling prompts the user to restart apps.
4. **UI discoverability (`MiuixScreen.kt:270-291`, `MaterialScreen.kt:342-357`)**:
   - The `Google Wallet` toggle is collapsed under the `Lock screen shortcuts` (`QUICK_ENTRIES`) expandable row (`lockOpen = false` initially), though it remains independently toggleable (`enabled = available`).

---

## 4. Google Wallet Package & `PresentationModeActivity` (`QUICKDRAW`) Resolution

- **Policy constants (`xgoogle/.../WalletPowerPolicy.java:5-19`)**:
  - Package: `com.google.android.apps.walletnfcrel`
  - Action: `com.google.android.apps.wallet.main.QUICKDRAW`
  - Activity: `com.google.android.apps.wallet.pmode.PresentationModeActivity`
- **Live Mi 10S Verification**:
  - Installed package: `com.google.android.apps.walletnfcrel` (`versionName=26.44.1009480308`, `versionCode=934023188`, `minSdk=32`, `targetSdk=37`).
  - `cmd package resolve-activity --brief -a com.google.android.apps.wallet.main.QUICKDRAW com.google.android.apps.walletnfcrel/com.google.android.apps.wallet.pmode.PresentationModeActivity` resolves cleanly to `com.google.android.apps.walletnfcrel/com.google.android.apps.wallet.pmode.PresentationModeActivity`.
  - `dumpsys package com.google.android.apps.walletnfcrel` confirms `PresentationModeActivity` declares `android.intent.category.DEFAULT` intent filters for both `com.google.android.apps.wallet.main.QUICKDRAW` and `com.google.android.apps.wallet.main.TAP_EVENT`.
  - Lock-screen corner shortcut `xgoogle://keyguard/wallet` (`xgoogle/src/main/res/xml/miui_keyguard_shortcuts.xml:23-30`) resolves cleanly to `io.github.leekin2.xapps/io.github.leekin2.xgoogle.KeyguardLaunchActivity` (`cmd package resolve-activity` verified).
- **MIUI AppOps & Lock-Screen Security Boundary**:
  - Because `/data/adb/modules/xapps` (containing `grant-google.sh`) is not installed on this Mi 10S, `appops get com.google.android.apps.walletnfcrel` reports `MIUIOP(10008): ignore` (background start) and `MIUIOP(10020): ignore` (Show on lock screen).
  - `WalletPowerHooks.showQuickDrawWhenLocked()` (`ActivityRecord#canShowWhenLocked`, confirmed active in `system_server`) narrowly permits `PresentationModeActivity` + `QUICKDRAW` to display over lock screen when `WALLET` is enabled, without modifying appops globally.
  - **Security intact**: `openGoogleWallet()` sets `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP | FLAG_ACTIVITY_NO_HISTORY | FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS`, `showOverLockScreen()` finishes QuickDraw on `ACTION_SCREEN_OFF`, and `WalletPreviewHooks` defers (never suppresses or fakes) `KeyguardManager#requestDismissKeyguard()` until window focus so Google Wallet still requires real biometric/PIN authentication.

---

## 5. Supported Android Settings Default NFC Payment App

- **Implementation (`xgoogle/.../WalletPayment.java:17-86`)**:
  1. Verifies `com.google.android.apps.walletnfcrel` is installed and enabled (`<queries>` L13).
  2. Verifies `PackageManager.FEATURE_NFC_HOST_CARD_EMULATION` (live Mi 10S `pm has-feature android.hardware.nfc.hce` -> `true`).
  3. Checks `RoleManager.isRoleAvailable("android.app.role.WALLET")`:
     - **`android.app.role.WALLET` was introduced in Android 15 (API 35) and does not exist on Android 13 (API 33).**
     - On API 33, `isRoleAvailable` returns `false`, so `useRole = false` and `roleIsGoogle = true`. This cleanly avoids calling `cmd role get-role-holders` (which was also added in Android 14+ and returns `Unknown command: get-role-holders` on live Mi 10S!).
  4. Reads `Settings.Secure.nfc_payment_default_component` (with `RootShell` fallback on `SecurityException`), verifies it matches `com.google.android.gms/*` and resolves to an enabled `ServiceInfo`.
  5. If not Google, resolves GMS's exported HCE service via `Intent(HostApduService.SERVICE_INTERFACE).setPackage("com.google.android.gms")` (`<queries>` L16 & L31) ending in `"TpHceService"` with `android.permission.BIND_NFC_SERVICE`, and writes `Settings.Secure.nfc_payment_default_component` as root.
- **Live Mi 10S Verification**:
  - `settings get secure nfc_payment_default_component` -> **`com.google.android.gms/com.google.android.gms.tapandpay.hce.service.TpHceService`** ✅.
  - `dumpsys package com.google.android.gms` confirms `com.google.android.gms/.tapandpay.hce.service.TpHceService` with `permission android.permission.BIND_NFC_SERVICE` and `action.HOST_APDU_SERVICE` ✅.
  - `com.miui.tsmclient` is installed on Mi 10S but is not referenced by `WalletPayment.java` and does not interfere with `nfc_payment_default_component` or power double-press when `double_click_power_key` is not `"mi_pay"`.

---

## 6. LSPosed Scope Retention on Reinstall, Parasitic LSPosed 2.x & Signing Compatibility

### 6.1 APK Signing Certificate Compatibility (Verified Live)
`apksigner verify --print-certs` and `keytool -list -v` confirm **100% identical signing certificates** across the live device and local build toolchain (`app/build.gradle:36` uses `signingConfig signingConfigs.debug`):

| Artifact | APK SHA-256 | Signer #1 Certificate SHA-256 | Signer DN |
|---|---|---|---|
| Installed `io.github.leekin2.xapps` (Mi 10S `5e4b5f4d`, v1.0.6 vc 146) | `3f96415473ed7133...` | **`eafa44fca6d0fe51d5ae13c76d33f40b54dadc30ae4eb6e403befe96e64a8391`** | `C=US, O=Android, CN=Android Debug` |
| Repo `XApps-1.0.6-thyme-a13.apk` | `D7B9C1679AAF0D5A...` | **`eafa44fca6d0fe51d5ae13c76d33f40b54dadc30ae4eb6e403befe96e64a8391`** | `C=US, O=Android, CN=Android Debug` |
| Repo `XApps-1.0.6-thyme-a13-debug.apk` | `BDFF61739BC467F7...` | **`eafa44fca6d0fe51d5ae13c76d33f40b54dadc30ae4eb6e403befe96e64a8391`** | `C=US, O=Android, CN=Android Debug` |
| Local `~/.android/debug.keystore` (`androiddebugkey`) | N/A | **`eafa44fca6d0fe51d5ae13c76d33f40b54dadc30ae4eb6e403befe96e64a8391`** | `C=US, O=Android, CN=Android Debug` |

- **Operational implication for Phase 16**: A hotfix build signed with the local debug keystore can be installed in place (`adb install -r`) on Mi 10S **without uninstalling** `io.github.leekin2.xapps`, preserving all 24 LSPosed scopes, `xgoogle`/`xsecurity` remote preferences, and APatch root grant.

### 6.2 Scope-Loss Risks on Google Wallet Uninstall / Reinstall
When `com.google.android.apps.walletnfcrel` is uninstalled and reinstalled, LSPosed automatically removes it from `io.github.leekin2.xapps`'s scope. Four defects in the current code leave the user stuck without Wallet hooks:
1. **`SettingsConnection.requestLaterScopes()` (`SettingsConnection.java:19, 90-105`)** (invoked automatically when `MigrationEntry.wakeModuleApp()` wakes XApps 30s after SystemUI boot) only checks hardcoded `LATER_SCOPES = {"com.miui.securitycore", "com.android.camera"}` and **never checks enabled features' required scopes** (such as `com.google.android.apps.walletnfcrel` when `FeaturePolicy.WALLET` is enabled).
2. **`MainActivity.requestMissingScope()` (`MainActivity.kt:104-121`)** only executes when the user manually opens XGoogle settings, writes `scope_asked_<pkg>_<firstInstallTime> = true` **before** receiving approval (with an empty `OnScopeEventListener {}`), and never retries. Because HyperOS suppresses LSPosed's scope-request notification (`MainActivity.kt:342`), the one-shot request is silently lost for the lifetime of that Wallet install. *(Secondary defect: L111 filters only `com.android.camera`, forgetting optional scopes `com.google.android.apps.photos`, `com.google.android.apps.maps`, and `com.xiaomi.scanner` from `scope.list`.)*
3. **Parasitic LSPosed 2.2.1 (`7912`) lacks `org.lsposed.manager`**: Verified live on Mi 10S (`pm list packages` confirms `org.lsposed.manager` is not installed). Tapping the yellow "Scopes missing" StatusCard executes `MainActivity.openModuleManager()` (`MainActivity.kt:367-379`), which only tries `org.lsposed.manager` and fails with `err_lsposed` ("Could not open the LSPosed manager").
4. **`ScopeWriter.java` limitations**:
   - Schema compatibility: `ScopeWriter.java:71-80, 121-123` **matches** live LSPosed 2.2.1's SQLite schema (`modules`, `modules_state`, `scope`, `module_configs`).
   - Operational caveats: `modules_config.db` runs in WAL mode (`-shm` + `-wal`) while `lspd` is running; `ScopeWriter.java:53` opens it read-write without `busy_timeout` (requiring full reboot to reload into `lspd`), only executes during root-module zip flash (`module/common.sh:88`), and never touches `com.google.android.apps.walletnfcrel` (not in `scope.list`).

---

## 7. Reboot Persistence, APatch Detection & Root-Module API 33 Compatibility

### 7.1 Power-Key Persistence & Rollback Lifecycle
| Event | Mechanism | Behavior on Mi 10S HyperOS 1.0 | Defect / Gap |
|---|---|---|---|
| **Wallet toggle ON** | `CompanionInstaller.applyHyperOsWalletPower(true)` (`CompanionInstaller.java:80-84`) | Saves prior `double_click_power_key` (`none`) to `/data/adb/xgoogle_double_click_power_key`, writes `launch_QAW_wallet` | Verified persisted across reboots (since `2026-11-25`) |
| **Normal reboot** | `module/boot-completed.sh:5-20` | Only manages `long_press_power_key` & `long_press_home_key` (`xgoogle_keys_backup`); does not touch `double_click_power_key` | HyperOS 1.0 does not reset `double_click_power_key` at boot, so `launch_QAW_wallet` persists naturally |
| **Wallet toggle OFF** | `CompanionInstaller.applyHyperOsWalletPower(false)` (`CompanionInstaller.java:86-87`) | Restores `/data/adb/xgoogle_double_click_power_key` unconditionally & deletes backup | Overwrites manual user changes to `double_click_power_key` (unlike `uninstall.sh:15`) |
| **Root module uninstall** | `module/uninstall.sh:8-37` | Waits for `sys.boot_completed=1`, restores `double_click_power_key` **only if** still `launch_QAW_wallet`, restores `xgoogle_keys_backup`, uninstalls `io.github.leekin2.xapps` | Must stay aligned with setting value (`launch_QAW_wallet` preserved in recommended Phase 16 fix) |
| **Standalone APK uninstall** | *(No root module installed — current Mi 10S state)* | `uninstall.sh` never runs | Leaves `/data/adb/xgoogle_double_click_power_key` and `double_click_power_key=launch_QAW_wallet` behind |

### 7.2 Active APatch vs. Stale KernelSU Detection (Live Evidence)
Live read-only inspection on Mi 10S (`5e4b5f4d`) uncovered a concrete APatch defect caused by leftover KernelSU binaries on a device migrated from KernelSU to APatch:

| Probe (Read-Only) | Live Mi 10S Output | Reliability for Root Manager Identification |
|---|---|---|
| `su -v` | **`0f3f42ba:APatch(FolkPatch)`** | **AUTHORITATIVE** — directly identifies active `su` provider |
| `su -V` | **`115404`** | Matches `/data/adb/ap/version` (`115404`) and `/data/adb/apd -V` (`apd 115404`) |
| `su -c 'echo $PATH'` | `...:/data/adb/ap/bin` | **RELIABLE** — active APatch appends `/data/adb/ap/bin` (not `/data/adb/ksu/bin`) |
| `/data/adb/ap/package_config` | `io.github.leekin2.xapps,0,1,10446,0,u:r:magisk:s0` | Confirms APatch owns root grants |
| `[ -x /data/adb/ksud ]` & `[ -x /data/adb/ksu/bin/ksud ]` | **BOTH TRUE (STALE!)** — `ksud -V` prints `zakozako 3.2.0`, while `ksud debug version` returns **`Kernel Version: 0`** | **UNRELIABLE** — false positive when stale KSU files remain on APatch! |
| `module/service.sh:13` | `if [ "$KSU" = true ] \|\| [ "$APATCH" = true ]; then exit 0; fi` | **CORRECT** — root manager exports `$APATCH=true` and runs `boot-completed.sh` directly |

**Affected Code Locations:**
1. **`xgoogle/src/main/java/io/github/leekin2/xgoogle/CompanionInstaller.java:63-66`**: Checks `/data/adb/ksu/bin/ksud` and `/data/adb/ksud` **before** `/data/adb/apd`. On Mi 10S, in-app companion installation will invoke stale `ksud` (`Kernel Version: 0`) instead of `/data/adb/apd`.
   - **Recommended minimal fix**: Check `su -v` first (`*APatch*|*FolkPatch*` -> `/data/adb/apd`, `*KernelSU*|*KSU*|*SukiSU*` -> `ksud`, `*MAGISK*` -> `magisk`), falling back to `command -v apd` / `ksud` / `magisk`.
2. **`module/status.sh:20`**: Checks `/data/adb/ksu/bin/busybox` before `/data/adb/ap/bin/busybox`. Should prefer `/data/adb/ap/bin/busybox` when `[ "$APATCH" = true ]` or `su -v` reports APatch.
3. **`module/boot-completed.sh:32`**: Runs `cmd role get-role-holders --user 0 android.app.role.SYSTEM_AUTOMOTIVE_PROJECTION`, which returns `Unknown command: get-role-holders` on Android 13 (API 33) (verified live), causing `cmd role add-role-holder` to run unconditionally on every boot.
4. **`xgoogle/src/main/assets/xapps-module.zip`**: Bundled `customize.sh` is out of sync with `module/customize.sh` (missing the Phase 9 HyperOS minimization block at `module/customize.sh:82-92`; needs repacking via `build-zip.sh` / `tools/package_release.py` whenever module scripts change).

---

## 8. Phase 16 Pre-Flight Configuration Checklist

For the Phase 16 hotfix and live Mi 10S verification:
1. Keep `Settings.System.double_click_power_key = "launch_QAW_wallet"` so `CompanionInstaller`, `uninstall.sh`, existing Mi 10S state, and HyperOS 2–4 remain unified without conflicting with Xiaomi Pay (`mi_pay`).
2. Keep existing HyperOS 2–4 / API 35+ hooks alongside the new HyperOS 1.0 / API 33 hooks (`MiuiKeyShortcutManager#needDelayPowerKey`, 5-arg `ShortCutActionsUtils#triggerFunction`, `BaseMiuiPhoneWindowManager#interceptPowerKey` screen-off guard); guard API 35+ `onWalletLaunchGestureDetected()` cleanly.
3. Harden `CompanionInstaller.applyHyperOsWalletPower(false)` (only restore if still `launch_QAW_wallet`) and `CompanionInstaller.install()` (detect active APatch via `su -v` before stale `ksud`), plus fix `MainActivity.changeSetting()` scope-request ordering and `requestMissingScope()` retry/optional-filter behavior if within Phase 16 minimal scope.
4. Install hotfix APK in place via `adb install -r` (verified signature-compatible: `eafa44fc...`), perform a full reboot (required for `system_server` hooks), and re-verify:
   - `adb shell "settings get system double_click_power_key; settings get secure nfc_payment_default_component"`
   - `adb shell "su -c 'grep -E \"WalletPowerHooks|WalletPreviewHooks|WALLET\" /data/adb/lspd/log/modules_*.log | tail -n 40'"`
   - Physical power button double-press test across: (a) screen-on unlocked, (b) screen-on locked, (c) screen-off/sleep — verifying QuickDraw opens over lock screen, real biometric/PIN prompt still triggers, and screen-off closes QuickDraw cleanly.

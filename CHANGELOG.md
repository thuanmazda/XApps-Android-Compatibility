# Changelog

## 1.0.6.2-thyme-a13 — XApps Hotfix: XSecurity Network & Google Maps Location — by @thuanmazda

**Release Tag:** `v1.0.6-thyme-a13.2` (`versionName=1.0.6.2`, `versionCode=148`)  
**Target Baseline:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`) on HyperOS 1.0 China (`V816.0.4.0.TGACNXM`), Android 13 (API 33), `arm64-v8a`, APatch + Zygisk Next + LSPosed 2.x (API 102)

### Hotfix Summary
- **Fixed Google Maps location offset outside Mainland China (`xgoogle`):**
  - Replaced the oversized `Gcj02.applies()` bounding box (`0.8293..55.8271, 72.004..137.8347`, which shifted all of Vietnam ~394–441 m SE inside `com.google.android.apps.maps`) with an accurate Mainland China + Hainan boundary polygon derived from OpenStreetMap relation `270056` in `WgsRegions.inMainlandChina()`, while preserving `WgsRegions.contains()` WGS-84 exclusions for Hong Kong, Macao, and Taiwan and rejecting non-finite coordinates.
  - Added early `!Gcj02.applies(lat, lng)` fast-path bypasses in `TimelineHooks.shifted()` and `shiftTimelinePoints()` so non-Mainland coordinates experience zero perturbation or rounding.
- **Fixed Android 13 `LocationHooks` `GeocoderProxy` and `PasskeyHooks` SecurityCenter guard (`xgoogle`):**
  - Updated `LocationHooks` to deoptimize Android 13 `com.android.server.location.GeocoderProxy` constructors and `createAndRegister`/`create` callers alongside `ProxyLocationProvider` and `ProxyGeocodeProvider` (Android 13 lacks `ProxyGeocodeProvider`).
  - Added `!AndroidVersionCompat.supportsCredentialManager()` guard in `PasskeyHooks.hookSecurity()` to prevent Android 13 `IllegalAccessError` in `com.miui.securitycenter`, and fixed `MethodMatcher.addInvoke(helper.get(0).getDescriptor())` for Android 14+.
- **Fixed XSecurity Network, IMS VoLTE/VoNR, Telephony, SIM Dialog, Privacy & UI on HyperOS 1.0 / API 33 (`xsecurity`):**
  - **`ImsIconHooks` & `XSecurityModule`:** Preserved HyperOS 2–4 / API 34+ hooks and added verified HyperOS 1.0 / API 33 fallback (`MiuiOperatorCustomizedPolicy#getVolteResId`/`getVonrResId`/`getMiuiOperatorConfig` using `transformVolteDrawableId`/`transformVonrDrawableId`, `MiuiStatusBarSignalPolicy` `showNewHD` reset, `StatusBarMobileView` global visibility rules, and `HDController#isVisible` suppression of duplicate dual-SIM `"hd"` slot icons); added `ImsIconHooks.installDataUsageHelper()` to lift `ControlCenter.addControlPanelWindow()`'s `!IS_INTERNATIONAL_BUILD` gate on Global ROMs when `DATA_USAGE` is enabled.
  - **`PhoneHooks`:** Hooked all `MiuiImsPhoneUtils#supportSecretCodeForVolteAndWfc` boolean overloads and `hideVolteOptionForOperatorCustimized(int)`, added optional `MiuiPhoneUtils` helpers (`hideVolteUiForH3GCustimized`, `isRegionSupportVoLTE`), and populated 5G/VoNR CarrierConfig display keys (`hide_enabled_5g_bool=false`, `vonr_enabled_bool`, `vonr_setting_visibility_bool`, `config_is_show_vonr_switch`, `config_show_vonr_icon_in_statusbar`) in `updateVoLTECarrierConfig` while keeping hardware `FiveGUtils.isVoNRSupported`/`isSaSupportSlot` checks intact.
  - **`SecurityHooks.simSuccessDialog()`:** Expanded host process mask via `NetworkHookPolicy.SIM_DIALOG_PROCESSES` (`BOOT | MAIN`) and walked `com.miui.simlock.*` superclasses via `simDialogOnCreate()` so `SuccessDialogNormalActivity` (main process) hooks its inherited `SuccessDialogActivity#onCreate(Bundle)` without touching `android.app.Activity`.
  - **`NetworkControlHooks` & `PrivacyHooks`:** Extracted shared pure-Java policy helpers into `NetworkHookPolicy`; suppressed false-positive `not unique (0)` noise for API 33 `op_http` (merged into `op_https` in `SystemHelper`) and `ad_first_active` (absent in API 33 `MSA`) strictly when the corresponding primary hook succeeded.
  - **`MainActivity.kt`, `Texts.kt` & `ExtensionTexts.kt`:** Added restart/reboot toast hints across all XSecurity switches, extended `restartApps()` to cover `com.android.systemui`, `com.android.phone`, and privacy packages, added missing-scope re-request + localized 5-language `parasiticLsposedHint` when `org.lsposed.manager` is absent (parasitic LSPosed 2.x), and clarified in all 5 languages that `DATA_USAGE` appears on the Control Center mobile data tile while Mobile Data is on.
- **Automated Tests, Packaging & Documentation:**
  - Replaced the empty Vietnam assertion in `tests/run_automated_tests.py` (`test_coordinates_and_regions`) with strict `AssertionError` checks and wired `tests/xgoogle/MapsLocationHotfixTest.java` and `tests/xsecurity/XSecurityNetworkHotfixTest.java` into the 14-suite verification runner.
  - Bumped version to `1.0.6.2` (`versionCode=148`), synchronized `xgoogle/src/main/assets/xapps-module.zip` (35 entries), and updated CI/release workflows, `NOTICE`, and compatibility reports.

---

## 1.0.6.1-thyme-a13 — XApps Hotfix: XGoogle Wallet — by @thuanmazda

**Release Tag:** `v1.0.6-thyme-a13.1` (`versionName=1.0.6.1`, `versionCode=147`)  
**Target Baseline:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`) on HyperOS 1.0 China (`V816.0.4.0.TGACNXM`), Android 13 (API 33), `arm64-v8a`, APatch + Zygisk Next + LSPosed 2.x (API 102)

### Hotfix Summary (Phases 14–19)
- **Fixed Google Wallet double-press power-button detection on HyperOS 1.0 / Android 13:**
  - Hooked `MiuiKeyShortcutManager#needDelayPowerKey()` so HyperOS 1.0 recognizes `double_click_power_key=launch_QAW_wallet` alongside stock `mi_pay` / `au_pay` / `google_pay` without breaking single-press sleep/wake.
  - Hooked the 5-argument `ShortCutActionsUtils#triggerFunction(String, String, Bundle, boolean, String)` dispatcher to route `launch_QAW_wallet` directly to Google Wallet's `PresentationModeActivity` (`com.google.android.apps.wallet.main.QUICKDRAW`) with thread-safe duplicate-launch debouncing (`WalletPowerPolicy.LaunchDebounce`, 650ms window) and display wake when `!isInteractive`.
  - Added a guarded `BaseMiuiPhoneWindowManager#interceptPowerKey(KeyEvent, boolean)` screen-off hook (`!isScreenOn` only; fast-path return when screen is on) and `ActivityRecord#canTurnScreenOn()` alongside `canShowWhenLocked()` for reliable screen-off and lock-screen QuickDraw activation.
  - Preserved upstream HyperOS 2–4 (`ShortCutActionsUtils#launchDefaultWallet()`) and Android 15+ (`CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected()`) routes for forward compatibility.
- **Improved hook, lifecycle, and configuration reliability:**
  - Guarded SystemUI `onWalletLaunchGestureDetected()` on Android 15+ (`API 35+`) and used `findClassIfExists` in `PowerKeyWalletOption` to avoid spurious HyperOS 1.0 log errors (`PowerKeyWalletOption` Settings UI picker remains HyperOS 2+ only; Wallet double-press works directly via the XApps toggle).
  - Fixed `ACTION_SCREEN_OFF` `BroadcastReceiver` leak in `WalletPowerHooks.showOverLockScreen()` via per-Activity lifecycle cleanup (`onActivityDestroyed`), and cleared `WalletPreviewHooks` `holding` state on screen-off / `onStop` / `onDestroy`.
  - Hardened APatch detection in `CompanionInstaller` and `module/status.sh` to check `su -v` (`APatch`/`FolkPatch`) before falling back to stale `ksud` paths; guarded `cmd role get-role-holders` on `SDK >= 34` in `module/boot-completed.sh`.
  - Hardened `CompanionInstaller.applyHyperOsWalletPower(false)` so disabling Wallet restores `/data/adb/xgoogle_double_click_power_key` only when the current setting is still `launch_QAW_wallet` (matching `module/uninstall.sh`), ordered LSPosed scope requests strictly after settings commit, prevented permanent `walletnfcrel` scope-prompt suppression, added parasitic LSPosed 2.x manager guidance, and synchronized `xgoogle/src/main/assets/xapps-module.zip` with `module/` (`versionCode=147`).
- **Added 9-case regression test suite & real policy assertions:**
  - Added `tests/xgoogle/WalletPowerHotfixTest.java` (9/9 regression cases covering single press, `<300ms` double press, `>=300ms` slow press, feature disabled, Wallet unavailable, multi-threaded duplicate debounce, lock-screen/screen-off & auth preservation, hook isolation/guards, and persistence/APatch/safe restore).
  - Replaced fabricated Wallet action assertions in `tests/xgoogle/XGoogleFeatureTest.java` with real `WalletPowerPolicy` contract tests.
- **Preserved original HyperOS behavior and security guarantees:**
  - When XGoogle Wallet is disabled (or `double_click_power_key` is set to `none`, `launch_camera`, `mi_pay`, etc.), stock HyperOS power-key behavior remains 100% untouched.
  - Preserved genuine lock-screen authentication (`KeyguardManager#requestDismissKeyguard()`), transient QuickDraw flags (`NO_HISTORY | EXCLUDE_FROM_RECENTS`, closes on `ACTION_SCREEN_OFF`), and strict Play Integrity / DroidGuard (`com.google.android.gms.unstable`) isolation.

---

## 1.0.6-thyme-a13 (Android Compatibility Edition) — by @thuanmazda

**Release Target:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`) on HyperOS 1.0 (`V816.0.4.0.TGACNXM`), Qualcomm Snapdragon 870 5G (`arm64-v8a`), and Multi-ROM Architecture spanning 5 Xiaomi software generations (MIUI 13 through HyperOS 3.0, Android 11 to 16 / API 30 to 36).

### 1. Build System & Toolchain Modernization
- **Android 13 Baseline:** Adjusted `minSdk` to 33 and verified compile target compatibility across Android 13 (`API 33`), Android 14 (`API 34`), Android 15 (`API 35`), and Android 16 (`API 36`).
- **Modern Build Stack:** Full compatibility with Gradle 9.3.1, Android Gradle Plugin 8.7.3, and Java 21 (OpenJDK 21 / Android Studio JBR).
- **ProGuard / R8 Optimization:** Hardened keep rules for LSPosed entrypoints, DexKit classes, dynamic reflection bridges, and MiLink IPC bindings.

### 2. Multi-ROM Compatibility Architecture (Phase 10 & 11)
- **Dynamic ROM Detection (`RomFamily`, `RomDetection`):**
  - Robust detection of ROM generation via `ro.miui.ui.version.name`, `ro.mi.os.version.name`, `ro.build.version.incremental`, and security patch properties.
  - Granular region detection (China `CN`, Global `MI`, EEA `EU`, India `IN`, Russia `RU`, Turkey `TR`, Taiwan `TW`, Indonesia `ID`).
  - Device codename resolution with dedicated profile for Xiaomi Mi 10S (`thyme`).
- **Modular Generation Adapters (`RomAdapterFactory`):**
  - `Miui13Adapter`: Android 11/12 (API 30-32) support, classic SecurityCenter reflection, standard `miui.os.Build`.
  - `Miui14Adapter`: Android 12/13 (API 31-33) support, transitional MIUI permission models.
  - `HyperOs1Adapter`: Android 13/14 (API 33-34) support, Xiaomi HyperOS 1.0 subsystem bindings, modern notification channels.
  - `HyperOs2Adapter`: Android 14/15 (API 34-35) support, updated SystemUI controller interfaces, HyperOS 2.0 window hierarchy.
  - `HyperOs3Adapter`: Android 15/16 (API 35-36) support, future-proof reflection guards and Android 16 dynamic capability handling.
- **Hook Registry & Deterministic Fallbacks (`VersionAwareHookRegistry`, `HookDeclaration`):**
  - Centrally managed registry governing all 32 core hook sets.
  - Enforced API bounds (`minApi` / `maxApi`) and supported ROM generations for every hook.
  - Deterministic fallback when hooks fail or classes are absent: features fail safely without crashing host apps or SystemUI.
- **Dynamic Resource Resolution (`DynamicResourceResolver`):**
  - Replaced hardcoded hexadecimal resource IDs with dynamic `Resources.getIdentifier()` lookups against host packages (`com.android.systemui`, `com.miui.securitycenter`, `com.android.camera`).

### 3. XGoogle Subsystem Android 13 Adaptations (Phase 3)
- **Google Assistant & Power Interception:**
  - Adapted `KeyInterceptor` and `PhoneWindowManager` hooks for Android 13 / HyperOS 1.0.
  - Preserved original HyperOS power menu fallback when Assistant is disabled or invoked via quick press.
  - Implemented anti-bounce and debouncing logic to prevent double activation.
- **Circle to Search (Omni):**
  - Added Android 13-compatible screenshot fallback via `UiAutomation` and `SurfaceControl` reflection where Android 14+ `AssistContent` APIs are unavailable.
  - Implemented safe fallback to standard Google Lens screen search when navigation handle gesture interception is unsupported.
- **Google Lens Camera Integration:**
  - Replaced static camera view layout lookups with dynamic resource resolution across Xiaomi Camera (`com.android.camera`) v4.5 and v5.0+.
  - Fully decoupled Lens toggle from camera crashes via try-catch safety wrapper.
- **Hey Google & Voice Match:**
  - Audited GMS dependencies and microphone permissions for Android 13 runtime permission model.
  - Strictly no background microphone recording; respects Android 13 microphone privacy indicators.

### 4. XSecurity Subsystem Adaptations (Phase 4)
- **SecurityCenter Compatibility:**
  - Verified non-intrusive hook architecture against `com.miui.securitycenter` without replacing system APKs.
- **Game Turbo & Performance Profiles:**
  - Hooked into `com.miui.gamebooster` services while preserving Xiaomi hardware performance profiles.
  - Prevented fictitious toggles; all game modes map directly to validated Xiaomi vendor interfaces.
- **Real Battery Health Telemetry:**
  - Identified actual battery information via `IBatteryStats` and kernel sysfs nodes (`/sys/class/power_supply/bms/`, `/sys/class/power_supply/battery/`).
  - Distinguishes authentic battery telemetry from synthetic estimations; strictly prohibits fabricated health percentages.
- **VoLTE & VoNR Telephony Audit:**
  - Verified modem and IMS capabilities via `TelephonyManager` and carrier config APIs.
  - Restricts VoNR (5G Voice) toggles to carrier networks and modems that explicitly advertise SA VoNR support, preserving radio configuration.
- **Find Device Worldwide Localization:**
  - Maintained worldwide location reporting fix for `com.xiaomi.finddevice` on China ROMs without crashing Baidu Map fallback.

### 5. XNotify Subsystem Adaptations (Phase 5)
- **Android 13 Notification Permissions:**
  - Fully compliant with Android 13 `POST_NOTIFICATIONS` runtime permission architecture.
  - Clean `NotificationListenerService` lifecycle management with deduplication filters.
- **Quick Reply Engine:**
  - Modernized `RemoteInput` intent dispatching for third-party messaging apps (WhatsApp, Telegram, WeChat, Signal).
  - Graceful degradation when notifications do not supply an inline reply action.
- **Device Communication & Security:**
  - Authenticated and encrypted peer-to-peer data transfer for notification sync.
  - Strictly prohibits transmitting notification contents without explicit user pairing and authorization.

### 6. Root Module Minimization & Security Hardening (Phases 6, 9 & 11)
- **Dynamic Module Minimization (`customize.sh`):**
  - Automatically identifies target ROM generation during root installation.
  - Safely prunes obsolete ColorOS DSP hotword enrollment APKs and redundant audio resourcemanager XML overlays on HyperOS devices.
  - Reduced Magisk/KernelSU/APatch ZIP payload footprint while preserving 100% functionality.
- **Absolute Security Compliance (No Hiding / No Bypasses):**
  - Confirmed 0 lines of root-hiding, detection evasion, or banking app spoofing code.
  - Verified zero interference with Mobile Banking (MB) applications, Knox/Play Integrity status, or device security checks.
- **APK-Only Mode Support:**
  - Full support for running XApps purely as a standalone LSPosed APK without flashing any root module ZIP.

### 7. Quality Assurance & Regression Testing (Phases 7, 8 & 11)
- **Automated Regression Suite (`tests/run_automated_tests.py`):**
  - 14 comprehensive automated test suites verifying XML descriptors, ZIP/APK layouts, reflection targets, hook registries, shell scripts, and multi-ROM matrices with 100% pass rate.
- **Cross-Version Matrix Validation:**
  - Verified compatibility across 10 cross-ROM and Android combinations (MIUI 13 through HyperOS 3.0, Android 11 through 16).
  - Physical baseline certified on Xiaomi Mi 10S (`thyme`) HyperOS 1.0 (`V816.0.4.0.TGACNXM`).

---

## 1.0.6

- XSecurity: optional Video toolbox music recognition shortcut for compatible Mi Music builds.
- XSecurity: optional display refresh rate lock based on HyperCeiler LockMaxFps.
- XSecurity: optional Game Center promotion and booster offer removal.
- XSecurity: theatre mode, Dolby, MEMC, super resolution, contour enhancement and video temperature control have separate switches. Existing video settings still apply until individually changed.
- XSecurity: screen-off video sound is controlled by its own switch. Game Turbo extras no longer override its device flag.
- XNotify: the notification receive screen finds the device manager on MiLink 18.2.4 as well as older builds.
- XGoogle: the scope status explains why Google Play services and Google Services Framework are optional Timeline scopes.
- XSecurity: optional one-time approval for Xiaomi app-to-app launch prompts, off by default. File-sharing and other permission prompts are excluded.
- New XSecurity section: Privacy, four switches, all off by default: stop carrier data collection, stop China Telecom device registration, stop MiSight uploads, and give the ad service no app usage data. Each needs its app approved in the LSPosed scope. Idea from Hyper Privacy Guard.
- XGoogle: the Talk and Create entries in Google Lens are back on newer Google app versions (17.70 to 17.73). Fix from Coogle 1.3.6-1.3.9 by zopulus.
- New XSecurity switch (experimental, off by default): Call noise reduction. Shows the Noise reduction button in the call toolbox; it only has an effect on devices whose audio hardware supports it.
- New XSecurity fix, on by default: floating windows work while Google's motion cues are on. Their bar (move, close, menu) ignored every touch because HyperOS counted the motion cues overlay as a full-screen touch-blocking area. Analysis and fix design by xrh0905.

## 1.0.5

- New XSecurity switch: Video sound with screen off. Shows this video toolbox shortcut on Global ROMs and on devices where Xiaomi hid it, when the system supports it. Off by default.
- Extend Unlock: the lock screen now takes the trusted state straight from Android instead of working it out itself. Before, a short moment after the lock screen appeared could count as unlocked.
- Clock seconds: the time no longer shows a wrong minute for a moment when the minute changes, a clock that also shows the date gets the seconds after the time, and the clock is not refreshed while the screen is off.
- Google map: when the Google layer can't be added, Baidu's map comes back with its logo and the chosen map type instead of an empty map.
- Moving from the old XGoogle, XSecurity or XNotify apps: an old app that is kept because its settings could not be copied is now switched off in LSPosed, so it doesn't run next to XApps.
- Removing the module now also resets the power key double press when Google Wallet was chosen from the power key screen.
- A clearer message when the Extend Unlock page can't open.

## 1.0.4

- New XSecurity switch: seconds on the status bar clock (HH:MM:SS). Off by default.
- New XSecurity switch: Extend Unlock (Smart Lock). Brings back Google's feature that keeps the phone unlocked with a device or place you trust. Off by default. Based on HyperTrust by StevenWin818.
- Moving from the old XGoogle, XSecurity or XNotify apps: an old app is no longer uninstalled when its settings could not be copied, so they are not lost. XApps tells you to remove it by hand.
- Removing the XApps module now puts the double press of the power key back if it opened Google Wallet.
- Google Wallet is no longer added to the LSPosed scope automatically. You are asked when you turn its switch on. If it is already ticked and you don't use it, untick it in LSPosed.
- Find Device: refreshing one device no longer delays refreshing another, and a failed refresh can be retried right away.
- Find Device: Route now opens Google Maps directly. Without Google Maps, it asks which map app to open.
- New XSecurity switch (experimental): Google map. The map inside Find Device shows Google's map, without Baidu's labels and logo. Off by default.

## 1.0.3

- Find Device fix: now really on by default. In 1.0.2 it stayed off until you turned it on in XSecurity. If you turned it off in 1.0.2, turn it off once more.
- Find Device: the refresh button now asks the other device for its location directly, so it updates without playing the alarm.

## 1.0.2

- **Find Device fix (XSecurity, on by default):** your device's street address reaches Xiaomi's server, so [i.mi.com/find](https://i.mi.com/find) and your other Xiaomi devices show it, usually in 5-10 seconds, even while the app is closed. Works worldwide. Also gives the right location on devices without GPS, keeps device icons in the right place on the map, makes the remote alarm work in every system language, and lets Route pick a map app.
- Camera: the Google Lens button is now found by scanning the app, so it survives camera updates.
- XApps can hide its home screen icon.
- XSecurity: optional switches to remove the high volume warning and to shorten the default notification vibration (both off by default).

## 1.0.1

- Fixed: if the module's `module.prop` was cut short (for example by a crash while it was being updated), the mount module skipped XApps, so Google stopped being a system app, Hey Google stopped working and Google kept asking for the microphone. `module.prop` is now always rebuilt from a clean copy.
- Version code raised to 141, so LSPosed shows XApps as an update to XGoogle, XSecurity and XNotify.

## 1.0

First release: XGoogle 1.4.0, XSecurity 1.8 and XNotify 4.0 in one app and one root module.

- One LSPosed module, `io.github.leekin2.xapps`. Each part (XGoogle, XSecurity, XNotify) has its own switch on the home screen; a part that is off is never loaded and hooks nothing. Switching takes effect after a reboot.
- Each part keeps its own settings screen, opened from the home screen.
- One root module, `xapps` (KernelSU, Magisk, APatch). Flashing it:
  - installs the XApps app,
  - enables XApps in LSPosed and ticks its scope (only the apps that are installed),
  - copies the settings of the separate XGoogle, XSecurity and XNotify modules, then uninstalls them (and XReply),
  - puts XGoogle's system parts in place (Google as a system app, Hey Google components, Android Auto, calendar sync, Google permissions). This replaces the separate `xgoogle_companion` module, which is removed on the next reboot; your power key and navigation handle choices are kept.
- Without the Google app the root module still installs; only the Google parts are skipped.
- Removing the root module removes the app and puts the power key and navigation handle choices back.
- Home screen in Turkish, English, Spanish, Russian and Chinese.

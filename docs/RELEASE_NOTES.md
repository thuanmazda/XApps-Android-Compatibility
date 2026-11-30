# Release Notes: XApps — XGoogle Wallet Hotfix (`v1.0.6-thyme-a13.1`)

**Release Title:** `XApps — XGoogle Wallet Hotfix`  
**Release Tag:** `v1.0.6-thyme-a13.1` (`versionName=1.0.6.1`, `versionCode=147`)  
**Original Upstream:** [Leekin2/XApps](https://github.com/Leekin2/XApps) (`v1.0.6`, base commit `e68b002`)  
**Original Creator & Upstream Development:** [@Leekin2](https://github.com/Leekin2)  
**Android 13 Port, Hotfix Implementation & Modifications:** [@thuanmazda](https://github.com/thuanmazda)  
**Release Date:** November 30, 2026  
**License:** [GNU Affero General Public License v3.0 (AGPL-3.0)](../LICENSE)

---

## 1. Executive Summary

`v1.0.6-thyme-a13.1` (`1.0.6.1`, `versionCode=147`) is a targeted, forward-compatible hotfix release for **XApps Android Compatibility Edition** resolving the **XGoogle Wallet double-press power button** incompatibility on **Xiaomi HyperOS 1.0 / Android 13 (API 33)**.

Upstream XGoogle targeted HyperOS 2–4 / Android 15+ APIs (`ShortCutActionsUtils#launchDefaultWallet()`, `CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected()`, and `PowerKeyWalletOption` in `com.miui.securitycore`) that do not exist on Android 13 / HyperOS 1.0, while HyperOS 1.0's `MiuiKeyShortcutManager#needDelayPowerKey()` rejected `double_click_power_key=launch_QAW_wallet`. This hotfix adds verified HyperOS 1.0 / API 33 hooks alongside the existing HyperOS 2–4 / API 35+ routes, hardens APatch/configuration/lifecycle handling, synchronizes the bundled companion ZIP (`versionCode=147`), and adds a 9-case automated regression suite.

---

## 2. What Changed in `v1.0.6-thyme-a13.1` (`1.0.6.1`)

### XGoogle Wallet Double-Press Power Hotfix
- **HyperOS 1.0 / Android 13 Power Double-Press Routing (`WalletPowerHooks.kt`, `WalletPowerPolicy.java`):**
  - Hooked `MiuiKeyShortcutManager#needDelayPowerKey()` so HyperOS 1.0 recognizes `double_click_power_key=launch_QAW_wallet` alongside stock `mi_pay` / `au_pay` / `google_pay` without altering single-press sleep/wake.
  - Hooked 5-argument `ShortCutActionsUtils#triggerFunction(String, String, Bundle, boolean, String)` once to launch Google Wallet QuickDraw (`com.google.android.apps.walletnfcrel` / `PresentationModeActivity` / `com.google.android.apps.wallet.main.QUICKDRAW`) with thread-safe `WalletPowerPolicy.LaunchDebounce` (650ms guard) and clean display wake when `!isInteractive`.
  - Added guarded `BaseMiuiPhoneWindowManager#interceptPowerKey(KeyEvent, boolean)` screen-off handling (`!isScreenOn` only; fast-path return when screen is on) and `ActivityRecord#canTurnScreenOn()` alongside `canShowWhenLocked()`.
  - Preserved upstream HyperOS 2–4 (`ShortCutActionsUtils#launchDefaultWallet()`) and Android 15+ (`CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected()`, gated on API 35+) routes.
- **Lock-Screen Lifecycle & Security Preservation (`WalletPowerHooks.kt`, `WalletPreviewHooks.java`):**
  - Fixed `ACTION_SCREEN_OFF` `BroadcastReceiver` leak in `showOverLockScreen()` via per-`Activity` `WeakHashMap` + `onActivityDestroyed` cleanup.
  - Reset `WalletPreviewHooks` `holding` state on `ACTION_SCREEN_OFF`, `onStop`, and `onDestroy` so QuickDraw always closes on screen-off.
  - Preserved genuine Android lock-screen authentication (`KeyguardManager#requestDismissKeyguard()`), transient QuickDraw flags (`NO_HISTORY | EXCLUDE_FROM_RECENTS`), and Play Integrity / DroidGuard (`com.google.android.gms.unstable`) isolation.
- **Configuration, APatch & Scope Hardening:**
  - `CompanionInstaller.java` & `module/status.sh`: Check active root manager via `su -v` (`APatch` / `FolkPatch` -> `/data/adb/apd` & `/data/adb/ap/bin/busybox`) before falling back to stale `ksud` paths.
  - `CompanionInstaller.applyHyperOsWalletPower(false)`: Restores `/data/adb/xgoogle_double_click_power_key` only if `double_click_power_key` still equals `launch_QAW_wallet` (matching `module/uninstall.sh`).
  - `module/boot-completed.sh`: Guards `cmd role get-role-holders` on `SDK >= 34` (Android 13 uses `dumpsys role` fallback).
  - `MainActivity.kt` & `SettingsConnection.java`: Orders LSPosed scope requests strictly after settings commit, prevents permanent suppression of missing `walletnfcrel` scope prompts, and handles parasitic LSPosed 2.x (where `org.lsposed.manager` is absent).
  - `PowerKeyWalletOption.kt`: Quietly skips absent HyperOS 2+ Settings activity via `findClassIfExists` on HyperOS 1.0.
  - Rebuilt and synchronized `xgoogle/src/main/assets/xapps-module.zip` (`version=1.0.6.1`, `versionCode=147`) with `module/`.
- **Automated Regression Tests:**
  - Added 9-case `tests/xgoogle/WalletPowerHotfixTest.java` and updated `tests/xgoogle/XGoogleFeatureTest.java` to assert against real `WalletPowerPolicy.java` (14/14 automated suites passing).

---

## 3. Verified Compatibility & Honest Limitations

### Live Hardware Verified (Phase 17 QA & Final `1.0.6.1` Pre-Publish Smoke Check — PASS)
- **Device / ROM:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`), HyperOS 1.0 China (`V816.0.4.0.TGACNXM`), Android 13 (API 33), `arm64-v8a`
- **Root / Xposed Stack:** APatch `115404` (`FolkPatch`) + Zygisk Next `1.5.2 (864)` + LSPosed `v2.2.1 (7912)` (API 102)
- **Verified Live (`XApps-1.0.6.1-thyme-a13.apk`, `versionCode=147`, `versionName=1.0.6.1`):**
  - Safe in-place `adb install -r` upgrade preserved `firstInstallTime`, LSPosed scopes, APatch root grant, and `feature_wallet=true`.
  - Post-reboot LSPosed log confirmed `XGoogle 1.0.6.1 loaded in system` + all 6 `system_server` & SystemUI Wallet hooks + `walletnfcrel` (`WalletPreviewHooks` & `showOverLockScreen`) with **0 warnings/errors**.
  - Hardware power-key `sendevent` tests passed across single press (sleep/wake/QuickDraw-close), slow two-press (`634ms` -> 0 launches), double press (`112ms` final `1.0.6.1` smoke check, `145ms` lock screen, `290ms` screen-off, `122ms` post-`force-stop` cold restart -> exact 1x `PresentationModeActivity` `QUICKDRAW` launch, 0 duplicates, 0 `IntentReceiverLeaked`), disabled setting (`double_click_power_key=none` -> 0 launches), lock-screen security intact (`mSecure: true`, `mCanDismissLockScreen: false`, `mTrusted: false`, `mDebugUnlocked: false`, `KeyguardManager#requestDismissKeyguard()` preserved), full reboot persistence, LSPosed reload, and zero regressions in other XGoogle, XSecurity, and XNotify hooks.

### Known Limitations & User Manual Checklist
- **HyperOS Settings Picker UI (`PowerKeyWalletOption`):** HyperOS's native Settings double-press picker entry remains **HyperOS 2+ only**. On HyperOS 1.0, configure Google Wallet double-press directly via **XApps -> XGoogle -> Lock screen shortcuts -> Google Wallet**.
- **Manual User Checks (see [`docs/PHASE_17_QA_REPORT.md`](PHASE_17_QA_REPORT.md)):**
  - Physical unlocked home-screen double-press.
  - Physical biometric/PIN prompt & live NFC tap-to-pay transaction at a merchant POS terminal.
  - In-app `feature_wallet` OFF -> ON toggle round-trip in XApps UI.

---

## 4. Package Verification & SHA-256 Checksums

All release artifacts for `v1.0.6-thyme-a13.1` are built cleanly with R8 (`minSdkVersion=33`, `targetSdkVersion=36`, `arm64-v8a`, `applicationId=io.github.leekin2.xapps`, `versionCode=147`, `versionName=1.0.6.1`):

| Artifact | Size (Bytes) | SHA-256 Checksum |
| :--- | :--- | :--- |
| **`XApps-1.0.6.1-thyme-a13.apk`** | `9,085,880` (~8.66 MiB) | `276CE02122B22B1D701913C0483B8936FDF0FFC81272364F1BA45EB86A4994B6` |
| **`XApps-1.0.6.1-thyme-a13-debug.apk`** | `76,348,336` (~72.81 MiB) | `7A188E86490DE0569836968E713D5B80E1E116F0FAA37353B037D2C9C3488C51` |
| **`XApps-1.0.6.1-thyme-a13.zip`** | `11,333,889` (~10.81 MiB) | `348EE7916E25F2D0660A13E4D82571EF066199A0D0EC839C761A6509DF6D9E0F` |

```text
276CE02122B22B1D701913C0483B8936FDF0FFC81272364F1BA45EB86A4994B6  XApps-1.0.6.1-thyme-a13.apk
7A188E86490DE0569836968E713D5B80E1E116F0FAA37353B037D2C9C3488C51  XApps-1.0.6.1-thyme-a13-debug.apk
348EE7916E25F2D0660A13E4D82571EF066199A0D0EC839C761A6509DF6D9E0F  XApps-1.0.6.1-thyme-a13.zip
```

---

## 5. Upgrade & Rollback Instructions

- **APK-Only Upgrade (from `v1.0.6-thyme-a13`):**  
  Install `XApps-1.0.6.1-thyme-a13.apk` in place (`adb install -r XApps-1.0.6.1-thyme-a13.apk` — verified identical signing certificate SHA-256 `eafa44fc...`), verify `android`, `com.android.systemui`, and `com.google.android.apps.walletnfcrel` are in LSPosed scope, and **reboot**.
- **Root Companion Module Upgrade (Magisk / KernelSU / APatch):**  
  Flash `XApps-1.0.6.1-thyme-a13.zip` directly over your existing `xapps` module and **reboot**.
- **Uninstall / Rollback:**  
  Removing the `xapps` module runs `module/uninstall.sh`, restoring `double_click_power_key` (only if still set to `launch_QAW_wallet`) and original power/home key bindings cleanly.

---

## 6. Attribution & License

- **Original Project & Upstream Development:** **[@Leekin2](https://github.com/Leekin2)** ([Leekin2/XApps](https://github.com/Leekin2/XApps))
- **Android 13 Compatibility Port, Multi-ROM Architecture & Wallet Hotfix Modifications:** **[@thuanmazda](https://github.com/thuanmazda)**
- **License:** Distributed under the **GNU Affero General Public License v3.0 (AGPL-3.0)**. See [`LICENSE`](../LICENSE), [`NOTICE`](../NOTICE), and [`CREDITS.md`](../CREDITS.md).

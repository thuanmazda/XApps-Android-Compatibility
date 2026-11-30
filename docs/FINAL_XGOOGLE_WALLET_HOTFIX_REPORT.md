# FINAL RELEASE REPORT: XAPPS — XGOOGLE WALLET DOUBLE-PRESS POWER HOTFIX (`v1.0.6-thyme-a13.1`)

**Project:** XApps Android 13 Compatibility Port (`XApps-Android-Compatibility`)  
**Release Title:** `XApps — XGoogle Wallet Hotfix`  
**Release Version:** `1.0.6.1` (`versionCode=147`)  
**Release Tag:** `v1.0.6-thyme-a13.1`  
**Hotfix Commit Hash:** `8eaef4735ac5310f713c49588da5a0eefc587325` (`8eaef47`)  
**GitHub Release URL:** https://github.com/thuanmazda/XApps-Android-Compatibility/releases/tag/v1.0.6-thyme-a13.1  
**Branch Published:** `android13-port` & `main` on `origin` (`https://github.com/thuanmazda/XApps-Android-Compatibility.git`)  
**Original Upstream:** [Leekin2/XApps](https://github.com/Leekin2/XApps) (`v1.0.6`, commit `e68b002`) — by **@Leekin2**  
**Android 13 Port & Hotfix Implementation:** **@thuanmazda**  
**License:** GNU Affero General Public License v3.0 (AGPL-3.0)  
**Publication Date:** November 30, 2026  
**Status:** **PUBLISHED & VERIFIED (PHASES 14–20 COMPLETE)**

---

## 1. Root Cause Summary

Bytecode disassembly of live Xiaomi Mi 10S (`V816.0.4.0.TGACNXM`) framework/SystemUI archives (`miui-services.jar`, `services.jar`, `MiuiSystemUI.apk`, `SecurityCoreAdd.apk`, `MiuiInputSettings_MIUI15.apk`) and live LSPosed logs (`docs/PHASE_14_ROOT_CAUSE_REPORT.md`, `docs/PHASE_15_HOOK_CONFIGURATION_REPORT.md`) proved that the failure was an **Android 13 / HyperOS 1.0 upstream API incompatibility** (zero port regressions from Phases 1–13):

1. **`MiuiKeyShortcutManager#needDelayPowerKey()` rejected `launch_QAW_wallet`:** On HyperOS 1.0, `needDelayPowerKey()` only accepts `"mi_pay"`, `"au_pay"`, and `"google_pay"`, causing `BaseMiuiPhoneWindowManager#interceptPowerKey` to drop double-press power gestures when XGoogle wrote `Settings.System.double_click_power_key=launch_QAW_wallet`.
2. **`ShortCutActionsUtils#launchDefaultWallet()` absent on HyperOS 1.0:** Upstream `WalletPowerHooks` hooked HyperOS 2–4's `launchDefaultWallet()`, throwing `NoSuchMethodException` on HyperOS 1.0 (`ShortCutActionsUtils` dispatches via 4-arg/5-arg `triggerFunction(...)`, and `launchGooglePay()` is stubbed to `return false` on China ROM).
3. **`CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected()` absent on Android 13:** Introduced in Android 15 (API 35+); threw `NoSuchMethodException` on API 33 SystemUI.
4. **Screen-off rapid double-press drop:** `BaseMiuiPhoneWindowManager#interceptPowerKey(KeyEvent, boolean)` drops `mDoubleClickPowerRunnable` when `!isScreenOn`.
5. **Secondary lifecycle & configuration gaps:** Uncleaned `ACTION_SCREEN_OFF` receiver (`IntentReceiverLeaked` risk), `WalletPreviewHooks` `holding` not cleared on screen-off, `PowerKeyWalletOption` throwing `ClassNotFoundException` on HyperOS 1.0 (`com.miui.securitycore`), stale `ksud` shadowing active APatch in `CompanionInstaller` & `module/status.sh`, `cmd role get-role-holders` unsupported on API 33 in `module/boot-completed.sh`, unconditional `applyHyperOsWalletPower(false)` overwrite, premature LSPosed scope requests, parasitic LSPosed 2.x manager handling, and out-of-sync `xgoogle/src/main/assets/xapps-module.zip`.

---

## 2. Fix Summary

Implemented cleanly with zero edits to `xsecurity/`, `xnotify/`, `common/`, or `app/` production source code while preserving HyperOS 2–4 / Android 15+ hooks and all Android/Google Wallet security guarantees (`docs/PHASE_16_IMPLEMENTATION_REPORT.md`):

- **Pure Policy & Concurrency Layer (`WalletPowerPolicy.java`):** Added deterministic, JVM-testable constants, decision helpers (`shouldEnableHyperOsDoublePressDelay`, `shouldInterceptTriggerFunction`, `isWithinDoublePressInterval`, `shouldHandleScreenOffDoublePress`, `shouldAllowLockScreenQuickDraw`, `shouldRestoreBackupOnDisable`), and thread-safe 650ms `LaunchDebounce`.
- **HyperOS 1.0 / Android 13 Runtime Hooks (`WalletPowerHooks.kt`):**
  - Hooked `MiuiKeyShortcutManager#needDelayPowerKey()` (`afterHookedMethod`) for `launch_QAW_wallet` when `WALLET` is enabled (preserving stock `mi_pay` / `au_pay` / `google_pay` and single-press behavior).
  - Hooked 5-arg `ShortCutActionsUtils#triggerFunction(String, String, Bundle, boolean, String)` (`beforeHookedMethod`) with 650ms `LaunchDebounce`, `!isInteractive` display wake (`wakeUp(long, int, String)` with 2-arg fallback), Wallet enablement & `resolveActivity` validation, and clean `Boolean` return.
  - Added `!isScreenOn` guard on `BaseMiuiPhoneWindowManager#interceptPowerKey(KeyEvent, boolean)` (fast-path return when `isScreenOn == true`) and `ActivityRecord#canTurnScreenOn()` alongside `canShowWhenLocked()` strictly for `PresentationModeActivity` + `QUICKDRAW`.
  - Guarded SystemUI `onWalletLaunchGestureDetected()` on Android 15+ (`API 35+`) and quietly skipped absent `PowerKeyWalletOption` via `findClassIfExists`.
  - Fixed `ACTION_SCREEN_OFF` receiver cleanup (`WeakHashMap` + `onActivityDestroyed`) and `WalletPreviewHooks` `holding` reset on screen-off / `onStop` / `onDestroy` while keeping `KeyguardManager#requestDismissKeyguard()` authentication untouched.
- **Configuration, APatch, & Build/CI Hardening:**
  - `su -v`-first APatch detection in `CompanionInstaller.java` & `module/status.sh`, `SDK >= 34` guard in `module/boot-completed.sh`, guarded `applyHyperOsWalletPower(false)` restore matching `module/uninstall.sh`, ordered LSPosed scope requests + parasitic LSPosed 2.x guidance in `MainActivity.kt` / `SettingsConnection.java`, version bump to `1.0.6.1` (`versionCode=147`), synced `xgoogle/src/main/assets/xapps-module.zip`, cross-platform `tests/run_automated_tests.py` (`resolve_java_tools()` + `--skip-packaged`), and `workflow_dispatch`-only `.github/workflows/release.yml` + SDK `36.0.0`/`36`/`37` in CI workflows.

---

## 3. Changed & Added Files (Hotfix Commit `8eaef4735ac5310f713c49588da5a0eefc587325`)

**36 files changed** (`+2,320 / -353` lines):
- **Core XGoogle & Root Module (11 files):** `xgoogle/src/main/java/io/github/leekin2/xgoogle/WalletPowerPolicy.java`, `WalletPreviewHooks.java`, `CompanionInstaller.java`, `SettingsConnection.java`; `xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/migration/WalletPowerHooks.kt`, `PowerKeyWalletOption.kt`; `xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/MainActivity.kt`, `ui/Texts.kt`; `xgoogle/src/main/res/values/strings.xml`; `module/boot-completed.sh`, `module/status.sh`, `module/module.prop`, `xgoogle/src/main/assets/xapps-module.zip`.
- **Tests, Build, Packaging & CI (7 files):** `build.gradle`, `tools/package_release.py`, `tests/run_automated_tests.py`, `tests/xgoogle/WalletPowerHotfixTest.java` (new), `tests/xgoogle/XGoogleFeatureTest.java`, `.github/workflows/ci.yml`, `.github/workflows/release.yml`, `SHA256SUMS.txt`.
- **Documentation & Engineering Reports (15 files):** `CHANGELOG.md`, `README.md`, `NOTICE`, `docs/XGOOGLE_FEATURE_MATRIX.md`, `docs/COMPATIBILITY_MATRIX.md`, `docs/KNOWN_LIMITATIONS.md`, `docs/INSTALLATION_GUIDE.md`, `docs/RELEASE_NOTES.md`, `docs/RELEASE_MANIFEST.md`, `docs/PHASE_14_ROOT_CAUSE_REPORT.md` through `docs/PHASE_19_DOCUMENTATION_REPORT.md` (new), plus this final report (`docs/FINAL_XGOOGLE_WALLET_HOTFIX_REPORT.md`).

---

## 4. Test & Device Validation Results

### 4.1 Clean Build & Automated Verification (`100% PASS`)
- **Clean Gradle Build:** `.\gradlew clean :app:assembleMi10sAndroid13Release :app:assembleMi10sAndroid13Debug` -> **`BUILD SUCCESSFUL in 6m 55s`** (323 tasks, R8 minified, resource-shrunk, `lintVitalMi10sAndroid13Release` clean, exit code `0`).
- **Automated Verification Suite (`python tests/run_automated_tests.py`):** **14/14 PASS** (both full mode and `--skip-packaged` pre-build CI mode), including `XGoogleFeatureTest` (7/7) and `WalletPowerHotfixTest` (9/9 cases compiled against real `WalletPowerPolicy.java`), XML/APK/ZIP/bundled-asset checks, Phase 7 crash audit, Phase 9 zero-root-hiding audit, Phase 10 Multi-ROM, and Phase 11 cross-version tests.
- **Metadata & Hygiene (`aapt2` / `apksigner` / secrets scan):** `package="io.github.leekin2.xapps"`, `versionCode=147`, `versionName="1.0.6.1"`, `minSdkVersion=33`, `targetSdkVersion=36`, `arm64-v8a`, `android:debuggable` absent in release APK, APK Signature Scheme v2 verified (`Signer #1 SHA-256: eafa44fca6d0fe51d5ae13c76d33f40b54dadc30ae4eb6e403befe96e64a8391` — 100% upgrade-compatible with `v1.0.6-thyme-a13`), 0 secrets/keys found, `LICENSE` (AGPL-3.0) unchanged.

### 4.2 Live Device Validation Status (Xiaomi Mi 10S `thyme` / `5e4b5f4d`)
- **Device & Environment:** Xiaomi Mi 10S (`M2102J2SC`), HyperOS 1.0 China (`V816.0.4.0.TGACNXM`), Android 13 (API 33), `arm64-v8a`, APatch `115404` (`FolkPatch`), Zygisk Next `1.5.2 (864)`, LSPosed `v2.2.1 (7912)` API 102.
- **Device Validation Verdict:** **PASS (LIVE VERIFIED ON FINAL `XApps-1.0.6.1-thyme-a13.apk`, `versionCode=147`)** — see `docs/PHASE_17_QA_REPORT.md` & Pre-Publish Smoke Check:
  - In-place `adb install -r XApps-1.0.6.1-thyme-a13.apk` succeeded preserving `firstInstallTime=2026-11-24 17:13:05`, all LSPosed scopes, APatch root grant, and `feature_wallet=true`.
  - Full `adb reboot` confirmed `XGoogle 1.0.6.1 loaded in system` + all 6 `system_server`/SystemUI Wallet hooks + `walletnfcrel` (`WalletPreviewHooks` & `showOverLockScreen`) loaded with **0 warnings/errors** and **0 crashes/ANRs**.
  - Hardware `KEY_POWER` `sendevent` tests passed: single press (sleep/wake/QuickDraw-close), slow two-press (`634ms` -> 0 launches), double press (`112ms` final `1.0.6.1` lock-screen check, `145ms` lock screen, `290ms` screen-off, `122ms` cold post-`force-stop` -> exact 1x `PresentationModeActivity` `QUICKDRAW`, 0 duplicates, 0 `IntentReceiverLeaked`), disabled fallback (`double_click_power_key=none` -> 0 launches), lock-screen security intact (`mSecure: true`, `mCanDismissLockScreen: false`, `mTrusted: false`, `mDebugUnlocked: false`), reboot & LSPosed reload persistence, and zero regressions in other XGoogle, XSecurity, and XNotify hooks.

---

## 5. Published Build Artifacts & SHA-256 Checksums

Verified live via GitHub Releases API (`GET /repos/thuanmazda/XApps-Android-Compatibility/releases/tags/v1.0.6-thyme-a13.1`, Release ID `462923214`, `draft=false`, `prerelease=false`, 4/4 assets byte-size matched):

| Artifact | Size (Bytes) | SHA-256 Checksum | Verified Download URL |
|---|---|---|---|
| **`XApps-1.0.6.1-thyme-a13.apk`** | `9,085,880` | `276CE02122B22B1D701913C0483B8936FDF0FFC81272364F1BA45EB86A4994B6` | https://github.com/thuanmazda/XApps-Android-Compatibility/releases/download/v1.0.6-thyme-a13.1/XApps-1.0.6.1-thyme-a13.apk |
| **`XApps-1.0.6.1-thyme-a13.zip`** | `11,333,889` | `348EE7916E25F2D0660A13E4D82571EF066199A0D0EC839C761A6509DF6D9E0F` | https://github.com/thuanmazda/XApps-Android-Compatibility/releases/download/v1.0.6-thyme-a13.1/XApps-1.0.6.1-thyme-a13.zip |
| **`XApps-1.0.6.1-thyme-a13-debug.apk`** | `76,348,336` | `7A188E86490DE0569836968E713D5B80E1E116F0FAA37353B037D2C9C3488C51` | https://github.com/thuanmazda/XApps-Android-Compatibility/releases/download/v1.0.6-thyme-a13.1/XApps-1.0.6.1-thyme-a13-debug.apk |
| **`SHA256SUMS.txt`** | `288` | `438450F7EB05A54975240C6B74788BD5F5AF7E11A8C96C27526BC78AC71672AC` | https://github.com/thuanmazda/XApps-Android-Compatibility/releases/download/v1.0.6-thyme-a13.1/SHA256SUMS.txt |

---

## 6. Remaining Limitations & Physical User Checklist

1. **HyperOS Settings Picker UI (`PowerKeyWalletOption`):** `com.miui.miinput.gesture.powerkey.DoubleClickPowerKeySettingsActivity` in `com.miui.securitycore` exists only on HyperOS 2+. On HyperOS 1.0, `PowerKeyWalletOption` safely no-ops instead of hooking obfuscated `com.miui.miinput` classes; configure Google Wallet double-press directly through **XApps -> XGoogle -> Lock screen shortcuts -> Google Wallet**.
2. **Wallet-Unavailable Live Test:** Not executed destructively on the user's live device (covered by `WalletPowerHotfixTest` Case 5 and `WalletPowerHooks` code review; gracefully returns `false` without crashing `system_server`).
3. **Physical User Checks (Intentionally Not Bypassed/Automated):**
   - Unlocked home-screen physical power double-press.
   - Lock-screen biometric/PIN prompt + "Open Wallet" interaction and real merchant NFC POS tap-to-pay transaction.
   - In-app `feature_wallet` OFF -> ON UI toggle round-trip inside XApps.
4. **Other ROM Generations:** MIUI 13/14, HyperOS 1 (Android 14), HyperOS 2, and HyperOS 3 remain classified as `PARTIAL` / `BUILD_ONLY` until verified on physical hardware.

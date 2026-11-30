# PHASE 16 IMPLEMENTATION REPORT: XGOOGLE WALLET DOUBLE-PRESS POWER HOTFIX

**Project:** XApps Android 13 Compatibility Port (`XApps-Android-Compatibility`)  
**Branch:** `android13-port`  
**Target Device / ROM:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`), HyperOS 1.0 China (`V816.0.4.0.TGACNXM`), Android 13 (API 33), `arm64-v8a`, APatch + LSPosed 2.2.1 (API 102)  
**Scope Policy:** Minimal, forward-compatible implementation preserving HyperOS 2–4 / Android 15+ hooks and all Android/Google Wallet security controls. No device installation, Git commit, or Git push performed in Phase 16.

---

## 1. Summary of Root Fixes Implemented

Building directly on the verified bytecode signatures and configuration findings in `docs/PHASE_14_ROOT_CAUSE_REPORT.md` and `docs/PHASE_15_HOOK_CONFIGURATION_REPORT.md`:

1. **Pure Policy & Concurrency Layer (`WalletPowerPolicy.java`)**:
   - Preserved `WALLET_PACKAGE`, `QUICKDRAW_ACTION`, `QUICKDRAW_ACTIVITY`, `isQuickDrawPreview(String, String)`, and `isGooglePayment(String)`.
   - Added pure, zero-reflection, JVM-testable policy constants and decision helpers:
     - `HYPEROS_DOUBLE_CLICK_SETTING = "double_click_power_key"`, `HYPEROS_ACTION = "launch_QAW_wallet"`
     - `DOUBLE_PRESS_TIMEOUT_MS = 300L`, `DUPLICATE_LAUNCH_GUARD_MS = 650L`, `ACTION_DOWN_CODE = 0`, `KEYCODE_POWER_CODE = 26`
     - `isWalletDoublePressAction(String)`
     - `shouldEnableHyperOsDoublePressDelay(boolean, boolean, String)`
     - `shouldInterceptTriggerFunction(boolean, String)`
     - `isWithinDoublePressInterval(long, long)`
     - `shouldHandleScreenOffDoublePress(boolean, boolean, int, int, int, String)`
     - `shouldAllowLockScreenQuickDraw(boolean, String, String)`
     - `shouldRestoreBackupOnDisable(String)`
     - Thread-safe `LaunchDebounce` (`tryAcquire(long)`, `tryAcquire(long, long)`, `reset()`).
2. **HyperOS 1.0 / Android 13 Power Double-Press & Lock-Screen Hooks (`WalletPowerHooks.kt`)**:
   - Preserved `ActivityRecord#canShowWhenLocked()`, HyperOS 2–4 `ShortCutActionsUtils#launchDefaultWallet()`, SystemUI `listenForShortcut()`, and `CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected()` (guarded on `AndroidVersionCompat.isAtLeastVanillaIceCream()` so API 33/34 skips cleanly without `NoSuchMethodException` warning spam).
   - Added isolated HyperOS 1.0 `runCatching` hooks in `hookHyperOs(loader)`:
     - **`MiuiKeyShortcutManager#needDelayPowerKey()` (`afterHookedMethod`)**: Checks `getFunction("double_click_power_key")` via `WalletPowerPolicy.shouldEnableHyperOsDoublePressDelay(...)` and returns `true` for `launch_QAW_wallet` when `FeaturePolicy.WALLET` is enabled (preserving stock `mi_pay` / `au_pay` / `google_pay` and single-press behavior when disabled).
     - **`ShortCutActionsUtils#triggerFunction(String, String, Bundle, boolean, String)` (`beforeHookedMethod`)**: Hooks the 5-arg dispatcher once (covering 4-arg callers without double-firing), enforces `launchDebounce.tryAcquire(SystemClock.elapsedRealtime())`, wakes the display ONLY if `!powerManager.isInteractive` (`wakeUp(uptimeMillis, 5, "double_click_power")` with `recoverCatching` fallback to 2-arg `wakeUp(uptimeMillis, "double_click_power")`), calls `openGoogleWallet(context, currentUser())`, resets debounce on failure, and returns `launched` (`false` gracefully when Wallet is missing/disabled).
     - **`BaseMiuiPhoneWindowManager#interceptPowerKey(KeyEvent, boolean)` (`afterHookedMethod`)**: Fast-path returns immediately when `isScreenOn == true` (never double-posting), and ONLY when `!isScreenOn` validates `WalletPowerPolicy.shouldHandleScreenOffDoublePress(...)` before posting `mDoubleClickPowerRunnable` onto `mHandler`.
     - **`ActivityRecord#canTurnScreenOn()` (isolated `runCatching` alongside `canShowWhenLocked()`)**: Returns `true` strictly for `PresentationModeActivity` + `QUICKDRAW` via `WalletPowerPolicy.shouldAllowLockScreenQuickDraw(...)` so screen-off double presses light up QuickDraw without bypassing keyguard auth.
   - Hardened `openGoogleWallet(context, user)` to check package enablement and `resolveActivity(...)`, catch `Throwable` (`ActivityNotFoundException` / `SecurityException`), and return `Boolean`.
   - Fixed `ACTION_SCREEN_OFF` `BroadcastReceiver` leak in `showOverLockScreen()` via synchronized `WeakHashMap<Activity, BroadcastReceiver>`, duplicate-registration check per `Activity` instance, and `Application.ActivityLifecycleCallbacks#onActivityDestroyed` cleanup.
3. **QuickDraw Lock-Screen Hold Lifecycle (`WalletPreviewHooks.java`)**:
   - Preserved `KeyguardManager#requestDismissKeyguard()` authentication flow intact.
   - Added `onScreenOff()`, `isScreenOff(Activity)`, and `Activity#onStop()` / `Activity#onDestroy()` hooks so `holding` cannot permanently block `finish()` / `finishAndRemoveTask()` when the screen turns off.
4. **Targeted Phase 15 Configuration Repairs**:
   - **`CompanionInstaller.java`**:
     - `applyHyperOsWalletPower(false)` now restores `/data/adb/xgoogle_double_click_power_key` ONLY if `double_click_power_key` still equals `launch_QAW_wallet` (matching `module/uninstall.sh`), and cleans up stale backup files otherwise.
     - `install()` (`moduleInstallCommand`) now checks `su -v` first (`*APatch*|*FolkPatch*` -> `/data/adb/apd`, `*KernelSU*|*KSU*|*SukiSU*` -> `ksud`, `*MAGISK*|*Magisk*` -> `magisk`) before path fallback so stale leftover `ksud` cannot hijack active APatch.
   - **`SettingsConnection.java` & `MainActivity.kt` (`Texts.kt` / `values/strings.xml`)**:
     - Added `SettingsConnection.requestMissingWalletScope(...)` to re-check enabled `WALLET_PACKAGE` on framework bind without permanent denial suppression.
     - Fixed `MainActivity.requestMissingScope()` so `scope_asked` is only persisted on `onScopeRequestApproved(...)` for non-Wallet scopes and never permanently suppresses re-prompting when `FeaturePolicy.WALLET` is enabled and `com.google.android.apps.walletnfcrel` is still missing (re-checked on `onResume()` as well).
     - Moved `requestFeatureScopes(key)` out of `changeSetting()` into `saveSetting()`'s `result.onSuccess` (and `installCompanion(true)`'s `result.onSuccess`) so `requestScopes()` never fires before `saveSetting()` commits.
     - Updated `openModuleManager()` to detect missing `org.lsposed.manager` cleanly (parasitic LSPosed 2.x), re-request missing app scopes if connected, and display `err_lsposed_parasitic` guidance instead of failing generically.
   - **`PowerKeyWalletOption.kt`**: Uses `findClassIfExists(ACTIVITY, loader)` to quietly skip absent HyperOS 2+ Settings activity on HyperOS 1.0 without hooking obfuscated `com.miui.miinput` classes.
   - **`module/boot-completed.sh` & `module/status.sh`**:
     - `boot-completed.sh`: Guards `cmd role get-role-holders` on `[ "$(getprop ro.build.version.sdk)" -ge 34 ]` with `dumpsys role` check on API 33.
     - `status.sh`: Checks `su -v` (`*APatch*|*FolkPatch*` -> `/data/adb/ap/bin/busybox`) before `/data/adb/ksu/bin/busybox` fallback.

---

## 2. Modified & Added Files

| File | Role | Change Summary |
|---|---|---|
| `xgoogle/src/main/java/io/github/leekin2/xgoogle/WalletPowerPolicy.java` | Core Policy | Added constants, decision methods, `LaunchDebounce` |
| `xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/migration/WalletPowerHooks.kt` | Runtime Hooks | Added HyperOS 1.0 power double-press, screen-off wake, `canTurnScreenOn`, `Boolean` fallback, receiver cleanup, API 35+ guard |
| `xgoogle/src/main/java/io/github/leekin2/xgoogle/WalletPreviewHooks.java` | Wallet Lock UI | Cleared `holding` on screen off / `onStop` / `onDestroy`; kept real keyguard auth |
| `xgoogle/src/main/java/io/github/leekin2/xgoogle/CompanionInstaller.java` | Installer / Keys | `su -v`-first root CLI detection; guarded `applyHyperOsWalletPower(false)` restore |
| `xgoogle/src/main/java/io/github/leekin2/xgoogle/SettingsConnection.java` | Scope Sync | Added `requestMissingWalletScope` & `currentService()` |
| `xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/MainActivity.kt` | Module UI | Ordered `requestScopes` after `saveSetting`, fixed `scope_asked` suppression, handled parasitic LSPosed |
| `xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/ui/Texts.kt` | UI Strings | Exposed `errLsposedParasitic` |
| `xgoogle/src/main/res/values/strings.xml` | Resources | Added `err_lsposed_parasitic` |
| `xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/migration/PowerKeyWalletOption.kt` | Settings Option | Quietly skip missing class on HyperOS 1.0 via `findClassIfExists` |
| `module/boot-completed.sh` | Boot Script | Guarded `cmd role get-role-holders` on SDK >= 34 |
| `module/status.sh` | Status Script | Preferred active APatch BusyBox via `su -v` |
| `tests/xgoogle/WalletPowerHotfixTest.java` | Regression Suite | Created 9-case Phase 16 Wallet hotfix test suite |
| `tests/xgoogle/XGoogleFeatureTest.java` | Feature Suite | Replaced fabricated action test with real `WalletPowerPolicy` assertions |
| `tests/run_automated_tests.py` | Test Runner | Compiled & executed `WalletPowerHotfixTest` + `XGoogleFeatureTest` against `WalletPowerPolicy.java` |
| `docs/PHASE_16_IMPLEMENTATION_REPORT.md` | Documentation | Phase 16 implementation summary and verification record |

---

## 3. Security Verification

- **Lock-screen authentication preserved:** `WalletPreviewHooks` retains `KeyguardManager#requestDismissKeyguard()` unchanged; `ActivityRecord#canShowWhenLocked()` and `ActivityRecord#canTurnScreenOn()` allow display strictly for Google Wallet's `PresentationModeActivity` + `QUICKDRAW` action (`WalletPowerPolicy.shouldAllowLockScreenQuickDraw`), never for full Wallet (`MainActivity`) or foreign packages.
- **Transient QuickDraw lifecycle:** `openGoogleWallet` continues using `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TOP | FLAG_ACTIVITY_NO_HISTORY | FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS`, and `ACTION_SCREEN_OFF` clears `holding` and finishes QuickDraw cleanly.
- **No integrity/payment bypasses:** `com.google.android.gms.unstable` (DroidGuard), NFC HCE security, and Play Integrity remain completely untouched; `PowerKeyWalletOption` avoids hooking obfuscated `com.miui.miinput` classes.

---

## 4. Compilation & Automated Test Verification

### 4.1 Gradle Source Compilation (`mi10sAndroid13` Release & Debug)

Command:
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"; .\gradlew :app:compileMi10sAndroid13ReleaseSources :app:compileMi10sAndroid13DebugSources
```

Result:
- **`BUILD SUCCESSFUL in 2m 41s`** (`94 actionable tasks: 56 executed, 38 up-to-date`, exit code `0`).
- Zero compilation errors across `:common`, `:xgoogle`, `:xnotify`, `:xsecurity`, and `:app` (`compileReleaseKotlin`, `compileReleaseJavaWithJavac`, `compileDebugKotlin`, `compileDebugJavaWithJavac`, `compileMi10sAndroid13ReleaseKotlin`, `compileMi10sAndroid13DebugKotlin`, `compileMi10sAndroid13DebugJavaWithJavac`).

### 4.2 Automated Verification Suite (`tests/run_automated_tests.py`)

Command:
```powershell
python tests/run_automated_tests.py
```

Result (`Command exited with code 0`):
- `[TEST 1/5]` XML permissions & sysconfig validation: **PASS** (10 files)
- `[TEST 2/5]` Release ZIP & APK integrity: **PASS**
- `[TEST 3/5]` `ReceiveScreenBindingTest`: **PASS**
- `[TEST 4/5]` `Gcj02` & `WgsRegions` coordinate tests: **PASS**
- `[TEST 5/5]` Root module shell script validation (12 scripts): **PASS**
- `[TEST 6/7]` Android 13 SDK gates & Passkey guards: **PASS**
- `[TEST 7/7]` Phase 2 `HookValidationTest`: **PASS**
- `[TEST 8/8]` Phase 3 `XGoogleFeatureTest` + Phase 16 `WalletPowerHotfixTest` (9/9 cases against real `WalletPowerPolicy.java`): **PASS**
  - Case 1: Single press
  - Case 2: Double press within `<300ms` interval
  - Case 3: Two presses outside `>=300ms` interval
  - Case 4: Feature disabled fallback
  - Case 5: Wallet unavailable/disabled fallback
  - Case 6: Duplicate callback prevention (`LaunchDebounce` including 8-thread concurrency + single 5-arg `triggerFunction` hook + screen-on fast-path)
  - Case 7: Lock-screen & screen-off launch request + real auth preservation
  - Case 8: Isolated hook registration & API 35+ / `PowerKeyWalletOption` guards
  - Case 9: Reboot/config persistence, `su -v` APatch detection, safe disable restore, and missing-scope recovery
- `[TEST 9/10]` Phase 4 `XSecurityFeatureTest`: **PASS**
- `[TEST 10/10]` Phase 5 `XNotifyFeatureTest`: **PASS**
- `[TEST 11/11]` Phase 7 Static, Crash, & Regression Audit: **PASS**
- `[TEST 12/13]` Phase 9 Root Module Integrity & Security Audit: **PASS**
- `[TEST 13/14]` Phase 10 Multi-ROM Compatibility Architecture Tests: **PASS**
- `[TEST 14/14]` Phase 11 Cross-Version Compatibility Testing: **PASS**
- Summary output: **`ALL TESTS PASSED SUCCESSFULLY.`**

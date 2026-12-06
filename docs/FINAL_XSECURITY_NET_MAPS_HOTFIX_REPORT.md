# FINAL RELEASE REPORT: XAPPS — XSECURITY NETWORK & GOOGLE MAPS LOCATION HOTFIX (`v1.0.6-thyme-a13.2`)

**Project:** XApps Android 13 Compatibility Port (`XApps-Android-Compatibility`)  
**Release Title:** `XApps — XSecurity Network & Google Maps Location Hotfix`  
**Release Version:** `1.0.6.2` (`versionCode=148`)  
**Release Tag:** `v1.0.6-thyme-a13.2`  
**Original Upstream:** [Leekin2/XApps](https://github.com/Leekin2/XApps) (`v1.0.6`, commit `e68b002`) — by **@Leekin2**  
**Android 13 Port & Hotfix Implementation:** **@thuanmazda**  
**License:** GNU Affero General Public License v3.0 (AGPL-3.0)  
**Report Date:** December 6, 2026  
**Status:** **VERIFIED LIVE ON MI 10S (`1.0.6.2` / `vc=148` POST-REBOOT + AFU) — READY FOR LOCAL COMMIT**

---

## 1. Root Cause Summary

Device DEX disassembly (`MiuiSystemUI.apk` `202207140`, `TeleService.apk`, `SecurityCenter.apk` `10.5.2-260718.0.1`, `SystemHelper.apk`, `MSA.apk`, `services.jar`, `ims-common.jar`), live `dumpsys`, and LSPosed logs on Xiaomi Mi 10S (`thyme` / `5e4b5f4d`, HyperOS 1.0 China `V816.0.4.0.TGACNXM`, Android 13 / API 33) established the exact causes of both defects:

### 1.1 Google Maps Location Offset & Android 13 `GeocoderProxy` / `PasskeyHooks` (`xgoogle/`)
1. **`Gcj02.applies()` bounding box captured Vietnam:** `Gcj02.java` tested `lat >= 0.8293 && lat <= 55.8271 && lng >= 72.004 && lng <= 137.8347 && !WgsRegions.contains(lat, lng)`, where `WgsRegions` only excluded Hong Kong, Macao, and Taiwan. As a result, `TimelineHooks` inside `com.google.android.apps.maps` injected a ~394–441 m Southeast GCJ-02 shift across Vietnam while Google Maps renders Vietnam in WGS-84. In addition, `tests/run_automated_tests.py` (`test_coordinates_and_regions`) had an empty `if (Gcj02.applies(10.8231, 106.6297))` block that silently ignored the failure.
2. **`LocationHooks` missed Android 13 `GeocoderProxy`:** API 33 `services.jar` uses `com.android.server.location.GeocoderProxy` (not `ProxyGeocodeProvider`), so ART inlined `CurrentUserServiceSupplier.createFromConfig` before `LocationHooks` could intercept `GeocodeProvider`.
3. **`PasskeyHooks.hookSecurity()` lacked API 34+ guard:** On API 33 `SecurityCenter 10.5.2`, `PasskeyHooks.hookSecurity()` was unguarded and `MethodMatcher.addInvoke` used `helper.get(0).toString()` instead of `getDescriptor()`, causing `IllegalAccessError` on `com.miui.securitycenter.Application.c0(...)`.

### 1.2 XSecurity Network, IMS VoLTE/VoNR, Telephony, SIM Dialog, Privacy & UI (`xsecurity/`)
1. **`ImsIconHooks` targeted HyperOS 2–4 / API 34+ only:** `MiuiOperatorCustomizedPolicy#getStatusBarVolteType(int)` and `MiuiMobileIconBinder$bind$1$1$10` do not exist in HyperOS 1.0 API 33 `MiuiSystemUI.apk`, throwing `NoSuchMethodException` / `ClassNotFoundException` and leaving stock China `"HD"` icons + dual-SIM `showNewHD` suppression active.
2. **`PhoneHooks` omitted VoNR/5G CarrierConfig keys & `MiuiImsPhoneUtils` overloads:** `TeleService` stock carrier defaults left `hide_enabled_5g_bool=true` and `vonr_enabled_bool`/`config_is_show_vonr_switch`/`config_show_vonr_icon_in_statusbar` off/missing; `MiuiImsPhoneUtils` also defines `()`, `(int)`, and `(PersistableBundle)` overloads plus `hideVolteOptionForOperatorCustimized(int)`.
3. **`SecurityHooks.simSuccessDialog()` process & inheritance mismatch:** Gated only on `BOOT` (`.bootaware`), missing `SuccessDialogNormalActivity` in `MAIN`, and called `getDeclaredMethod("onCreate", Bundle.class)` which fails with `NoSuchMethodException` when `SuccessDialogNormalActivity` inherits `onCreate` from `SuccessDialogActivity`.
4. **`PrivacyHooks` optional-target noise:** `op_http` is merged into `op_https` (`SystemHelper.apk` `Lc/d/a/b/g;.a`) and `ad_first_active` (`"getFirstActiveTime pkg="`) is absent in `MSA.apk`, producing misleading `not unique (0)` log lines; meanwhile `com.xiaomi.registration` and `com.miui.misightservice` are not installed on Mi 10S HyperOS 1.0 China.
5. **`MainActivity.kt` & UI guidance:** `openLsposed()` failed when `org.lsposed.manager` was absent (parasitic LSPosed 2.x), `restartApps()` omitted `com.android.systemui` / `com.android.phone` / privacy apps, most switches showed no restart hint, and `DATA_USAGE` text did not note that HyperOS 1.0 Control Center (`MiuiCellularTile`) only displays monthly data usage while Mobile Data is **ON**.

---

## 2. Implemented Fixes & Changed Files

### 2.1 Production Code (`xgoogle/` & `xsecurity/` — QA-approved, unmodified during release integration)
- **`xgoogle/` (5 modified):**
  - `xgoogle/src/main/java/io/github/leekin2/xgoogle/WgsRegions.java`: Preserved HK/Macao/Taiwan polygons; added `MAINLAND_CHINA_BOX` and 3,398-vertex `MAINLAND_CHINA` OSM relation `270056` Mainland + Hainan ring + `inMainlandChina(lat, lng)`.
  - `xgoogle/src/main/java/io/github/leekin2/xgoogle/Gcj02.java`: Updated `applies(lat, lng)` to check `Double.isFinite` + `WgsRegions.inMainlandChina(lat, lng) && !WgsRegions.contains(lat, lng)`.
  - `xgoogle/src/main/java/io/github/leekin2/xgoogle/TimelineHooks.java`: Added early `!Gcj02.applies(lat, lng)` bypasses in `shifted()` and `shiftTimelinePoints()`.
  - `xgoogle/src/main/java/io/github/leekin2/xgoogle/LocationHooks.java`: Added `com.android.server.location.GeocoderProxy` deoptimization (constructors + `createAndRegister` / `create`) alongside `ProxyLocationProvider` and `ProxyGeocodeProvider`.
  - `xgoogle/src/main/java/io/github/leekin2/xgoogle/PasskeyHooks.java`: Added `!AndroidVersionCompat.supportsCredentialManager()` guard in `hookSecurity()` and changed `helper.get(0).toString()` -> `helper.get(0).getDescriptor()`.
- **`xsecurity/` (9 modified, 1 new):**
  - `xsecurity/src/main/java/io/github/leekin2/xsecurity/NetworkHookPolicy.java` *(new)*: Shared pure-Java policy & hierarchy reflection helpers for IMS drawables/visibility, VoNR/5G CarrierConfig defaults, SIM dialog routing/superclass walk, firewall eligibility, and privacy miss formatting.
  - `xsecurity/src/main/java/io/github/leekin2/xsecurity/ImsIconHooks.java` & `XSecurityModule.java`: Preserved HyperOS 2–4 hooks, added HyperOS 1.0 API 33 drawable & visibility hooks (`MiuiOperatorCustomizedPolicy`, `MiuiStatusBarSignalPolicy`, `StatusBarMobileView`, `HDController`), and added `installDataUsageHelper()` for Global ROM Control Center `DATA_USAGE`.
  - `xsecurity/src/main/java/io/github/leekin2/xsecurity/PhoneHooks.java`: Hooked all `supportSecretCodeForVolteAndWfc` overloads + `hideVolteOptionForOperatorCustimized(int)`, optional `MiuiPhoneUtils` helpers, and applied `NetworkHookPolicy.vonr5gCarrierConfigDefaults()` in `updateVoLTECarrierConfig` while keeping hardware `FiveGUtils` checks intact.
  - `xsecurity/src/main/java/io/github/leekin2/xsecurity/SecurityHooks.java` & `NetworkControlHooks.java`: Fixed `simSuccessDialog()` (`SIM_DIALOG_PROCESSES = BOOT | MAIN`, `simDialogOnCreate` superclass walk) and unified `isEligibleApp()`.
  - `xsecurity/src/main/java/io/github/leekin2/xsecurity/PrivacyHooks.java`: Wired `answerOptional(..., primaryHooked, optionalNote)` + `NetworkHookPolicy.formatPrivacyMissMessage()` so real primary failures are never hidden.
  - `xsecurity/src/main/kotlin/io/github/leekin2/xsecurity/MainActivity.kt`, `ui/Texts.kt`, `ui/ExtensionTexts.kt`: Added universal restart/reboot hints, parasitic LSPosed 2.x scope re-request + 5-language hint, SystemUI/Phone/privacy app restart targets, and clarified `DATA_USAGE` Control Center summary across TR/EN/RU/ES/ZH.

### 2.2 Tests, Packaging, Version Bump, CI & Documentation
- **Tests & CI:** `tests/xgoogle/MapsLocationHotfixTest.java` *(new)*, `tests/xsecurity/XSecurityNetworkHotfixTest.java` *(new)*, `tests/run_automated_tests.py` (fixed empty Vietnam check + wired both new hotfix suites + `1.0.6.2` / `148` ZIP/APK checks), `tools/package_release.py`, `.github/workflows/ci.yml`, `.github/workflows/release.yml`.
- **Version & Assets:** `build.gradle` (`xappsVersionCode = 148`, `xappsVersionName = '1.0.6.2'`), `module/module.prop` (`version=1.0.6.2`, `versionCode=148`), `xgoogle/src/main/assets/xapps-module.zip` (cleanly rebuilt from `module/`, 35 entries, `4,722,902` B).
- **Documentation:** `CHANGELOG.md`, `NOTICE`, `CREDITS.md`, `README.md`, `docs/XSECURITY_FEATURE_MATRIX.md`, `docs/XGOOGLE_FEATURE_MATRIX.md`, `docs/COMPATIBILITY_MATRIX.md`, `docs/KNOWN_LIMITATIONS.md`, `docs/INSTALLATION_GUIDE.md`, `docs/RELEASE_NOTES.md`, `docs/RELEASE_MANIFEST.md`, and this report (`docs/FINAL_XSECURITY_NET_MAPS_HOTFIX_REPORT.md`).

---

## 3. Clean Build, Lint & Automated Test Results

### 3.1 Clean Build & Packaging (`1.0.6.2` / `versionCode=148`)
- **Gradle Command:** `.\gradlew clean :app:assembleMi10sAndroid13Release :app:assembleMi10sAndroid13Debug :app:lintVitalMi10sAndroid13Release --console=plain` -> **`BUILD SUCCESSFUL in 7m 11s`** (`323 actionable tasks`).
- **APK Metadata (`aapt2` & `apksigner`):**
  - `package='io.github.leekin2.xapps'`, `versionCode='148'`, `versionName='1.0.6.2'`, `minSdkVersion='33'`, `targetSdkVersion='36'`, `compileSdkVersion='37'`, `native-code='arm64-v8a'`, `android:debuggable` absent in release APK, single `classes.dex`.
  - Embedded `assets/xapps-module.zip` (`4,722,902` B, 35 entries) verified byte-for-byte identical to `xgoogle/src/main/assets/xapps-module.zip`; root ZIP `xapps.apk` verified byte-for-byte identical to `XApps-1.0.6.2-thyme-a13.apk`.
  - Signer #1 certificate SHA-256: `eafa44fca6d0fe51d5ae13c76d33f40b54dadc30ae4eb6e403befe96e64a8391` (upgrade-compatible with `1.0.6` and `1.0.6.1`).

### 3.2 Automated Verification Suite (`100% PASS`)
Both `python tests/run_automated_tests.py` (FULL) and `python tests/run_automated_tests.py --skip-packaged` passed **14/14 phases**:
- `[TEST 1/5]` 10 XML permissions & sysconfig files: **PASS**
- `[TEST 2/5]` Bundled `xapps-module.zip` (35 entries synced with `module/`), Root ZIP (`XApps-1.0.6.2-thyme-a13.zip`), Release APK (`XApps-1.0.6.2-thyme-a13.apk`): **PASS**
- `[TEST 3/5]` `ReceiveScreenBindingTest`: **PASS**
- `[TEST 4/5]` `CoordinateTest` (strict Vietnam `10.8231,106.6297` / `10.7769,106.7009` / `21.0285,105.8542` / `22.4850,103.9750` -> `false` & unperturbed; Beijing/Sanya -> `true`; HK/zero/NaN/Inf): **PASS**
- `[TEST 5/5]` 12 root shell scripts: **PASS**
- `[TEST 6/7]` Android 13 SDK gates & `PasskeyHooks` runtime guard: **PASS**
- `[TEST 7/7]` `HookValidationTest` (5/5 suites): **PASS**
- `[TEST 8/8]` `XGoogleFeatureTest` (7/7), `WalletPowerHotfixTest` (9/9), `MapsLocationHotfixTest` (57 boundary/region checks + invalid guards + `TimelineHooks`/`LocationHooks`/`PasskeyHooks` contracts): **PASS**
- `[TEST 9/10]` `XSecurityFeatureTest` (7/7), `XSecurityNetworkHotfixTest` (6/6 suites incl. `NetworkHookPolicy` + source contracts): **PASS**
- `[TEST 10/10]` `XNotifyFeatureTest`: **PASS**
- `[TEST 11/11]` Phase 7 Static, Crash & Regression Audit: **PASS**
- `[TEST 12/13]` Phase 9 Root Module Integrity & Zero Root-Hiding Audit: **PASS**
- `[TEST 13/14]` Phase 10 Multi-ROM Architecture Tests (`MultiRomTest` + 5 ROM adapters): **PASS**
- `[TEST 14/14]` Phase 11 Cross-Version Compatibility Testing: **PASS**

---

## 4. Live Mi 10S (`5e4b5f4d`) Post-Reboot & AFU Validation (`1.0.6.2` / `vc=148`)

Independent final QA (`@final-qa`) verified the packaged `XApps-1.0.6.2-thyme-a13.apk` (`versionCode=148`, `versionName=1.0.6.2`, `BB0F5DFB...4CBB`, byte-identical on-device `base.apk`) on Xiaomi Mi 10S (`5e4b5f4d`, HyperOS 1.0 China `V816.0.4.0.TGACNXM`, API 33) across a clean `adb reboot` (`sys.boot_completed=1`) and post-unlock AFU session (`State: RUNNING_UNLOCKED`):

- **`ImsIconHooks` (`com.android.systemui`) — PASS:** Logged `IMS icons: legacy (API 33) global Vo/LTE and Vo/NR drawables ready` and `global VoLTE visibility ready`; `dumpsys activity service com.android.systemui` confirmed `volteId=2131236309`, `vonrId=2131236324`, `showNewHD=false`, `showVonr=true`, and `mobile_volte` `VISIBLE` on Slot 1 (Viettel 4G `50x56`, `volte=true`) and Slot 2 (Vinaphone 5G `44x56`, `volte=true`, `vonr=true`).
- **`PhoneHooks` (`com.android.phone`) — PASS:** Logged `phone: VoLTE / VoWiFi / VoNR SIM menus ready`; `dumpsys carrier_config` (Phone 0 & 1) confirmed `hide_enabled_5g_bool=false`, `vonr_enabled_bool=true`, `vonr_setting_visibility_bool=true`, `config_is_show_vonr_switch=true`, `config_show_vonr_icon_in_statusbar=true`, `carrier_volte_available_bool=true`.
- **`TimelineHooks` (`com.google.android.apps.maps`) — PASS:** Launched Maps cleanly; `XGoogle`/`XSecurity 1.0.6.2` loaded, logged `TIMELINE com.google.android.apps.maps: US carrier reported through 21 method(s)` and `TIMELINE: 1 Timeline point constructor(s) shifted for the mainland map`, while `dumpsys location` delivered unshifted WGS-84 coordinates to Maps.
- **`LocationHooks` (`system_server`) — PARTIAL:** Logged `LOCATION: provider selection hooked` and `LOCATION: com.android.location.service.v3.NetworkLocationProvider picks the best system provider`; `GeocoderProxy` deoptimization succeeded without exception, and `dumpsys location` + `ServiceWatcher` confirmed `NetworkLocationProvider` bound to `com.google.android.gms/com.google.android.location.network.NetworkLocationService@2` (`enabled=true`, `connected=true`). **Honest gap on Mi 10S:** `ServiceWatcher: [GeocoderProxy]` remained bound to `com.xiaomi.metoknlp/com.xiaomi.location.metoknlp.MetokGeocodeService@1` (`GeocodeProvider` hook log did not fire), because `/system/framework/services.jar` `LocationManagerService.onSystemThirdPartyAppsCanStart()` can ART-`speed`-inline the small `GeocoderProxy.createAndRegister` (14 code units) -> `GeocoderProxy.<init>` (26 code units) -> `createFromConfig` (10 code units) chain when `LocationManagerService` itself is not deoptimized (unlike 47-code-unit `ProxyLocationProvider.<init>`).
- **`NetworkControlHooks`, `DATA_USAGE`, `PasskeyHooks`, `PrivacyHooks`, `GuardHooks`, `WalletPowerHooks`, `XNotify` — PASS:**
  - `com.miui.securitycenter`: `per-app network controls ready`; `PASSKEY: Security credential defaults require Android 14+ (skipped on Android 13)` across `system_server`, `settings`, and `securitycenter` (`.bootaware`/`.remote`/main) with **0 `IllegalAccessError`**.
  - `DATA_USAGE`: `data usage in control center ready` + `MiuiCellularTile` live `secondaryLabel=Used 3,49 GB`.
  - `PrivacyHooks` & `GuardHooks`: `systemhelper` (`op_http merged into op_https`, `hooks=3`), `systemAdSolution` (`ad_first_active absent`, `hooks=1`), `guardprovider` (`app list upload off ready`).
  - `WalletPowerHooks` & `XNotify`: All 6 HyperOS 1.0 Wallet hooks loaded + `dumpsys window policy` `mDoubleClickPower=launch_QAW_wallet`, `secure=true`; `XNotify` loaded cleanly; `logcat` confirmed **0 app crashes, 0 ANRs, 0 `IllegalAccessError`**.
- **Known Mi 10S Caveats:** `DATA_USAGE` Control Center mobile tile displays monthly usage only while Mobile Data is **ON**; VoNR menus/icons strictly respect SA + VoNR hardware capability; `com.xiaomi.registration` and `com.miui.misightservice` are absent on Mi 10S HyperOS 1.0 China; `sim_success_dialog_off=false` in live user preferences (statically verified against `SecurityCenter 10.5.2`); `LocationHooks` `GeocoderProxy` remains `MetokGeocodeService` on Mi 10S `services.jar` unless `LocationManagerService.onSystemThirdPartyAppsCanStart` is deoptimized in a future build.

---

## 5. Build Artifacts & SHA-256 Checksums (`SHA256SUMS.txt`)

| Artifact | Size (Bytes) | SHA-256 Checksum |
|---|---|---|
| **`XApps-1.0.6.2-thyme-a13.apk`** | `9,135,036` (~8.71 MiB) | `BB0F5DFB87FB52A71F512D0D1DC6FE38DA0DD2EA89898D32391F5E793F7D4CBB` |
| **`XApps-1.0.6.2-thyme-a13-debug.apk`** | `76,413,880` (~72.87 MiB) | `D61492FFACE6814A349A92A48AE3F46D69DAB75F874A374AAF37583C2350147A` |
| **`XApps-1.0.6.2-thyme-a13.zip`** | `11,357,071` (~10.83 MiB) | `47A641E54CB163B4EC4E195C7D4443DF45267D77808707E98BFA34D38A1E8018` |
| **`SHA256SUMS.txt`** | `288` | `AA31CACE87BAEFA17416EAC08816D02C1154796E0875AE7D7A9BE704380ECDA7` |

```text
BB0F5DFB87FB52A71F512D0D1DC6FE38DA0DD2EA89898D32391F5E793F7D4CBB  XApps-1.0.6.2-thyme-a13.apk
D61492FFACE6814A349A92A48AE3F46D69DAB75F874A374AAF37583C2350147A  XApps-1.0.6.2-thyme-a13-debug.apk
47A641E54CB163B4EC4E195C7D4443DF45267D77808707E98BFA34D38A1E8018  XApps-1.0.6.2-thyme-a13.zip
```

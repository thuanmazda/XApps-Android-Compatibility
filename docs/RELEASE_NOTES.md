# Release Notes: XApps — XSecurity Network & Google Maps Location Hotfix (`v1.0.6-thyme-a13.2`)

**Release Title:** `XApps — XSecurity Network & Google Maps Location Hotfix`  
**Release Tag:** `v1.0.6-thyme-a13.2` (`versionName=1.0.6.2`, `versionCode=148`)  
**Original Upstream:** [Leekin2/XApps](https://github.com/Leekin2/XApps) (`v1.0.6`, base commit `e68b002`)  
**Original Creator & Upstream Development:** [@Leekin2](https://github.com/Leekin2)  
**Android 13 Port, Hotfix Implementation & Modifications:** [@thuanmazda](https://github.com/thuanmazda)  
**Release Date:** December 6, 2026  
**License:** [GNU Affero General Public License v3.0 (AGPL-3.0)](../LICENSE)

---

## 1. Executive Summary

`v1.0.6-thyme-a13.2` (`1.0.6.2`, `versionCode=148`) resolves two major compatibility defects on **Xiaomi HyperOS 1.0 / Android 13 (API 33)** while preserving all HyperOS 2–4 hooks and `1.0.6.1` Google Wallet double-press functionality:

1. **Google Maps Location Offset Outside Mainland China (`xgoogle`):**
   - Upstream `Gcj02.applies()` checked a giant bounding box (`0.8293..55.8271°N`, `72.004..137.8347°E`) and only excluded Hong Kong, Macao, and Taiwan. That caused `TimelineHooks` inside `com.google.android.apps.maps` to shift all of Vietnam ~394–441 m Southeast into GCJ-02 while Google Maps renders Vietnam in WGS-84.
   - Replaced the box with an accurate OpenStreetMap relation `270056` Mainland China + Hainan boundary polygon (`WgsRegions.inMainlandChina`), kept `WgsRegions.contains()` HK/Macao/Taiwan exclusions intact, added early `!Gcj02.applies()` fast-path bypasses in `TimelineHooks`, deoptimized Android 13 `GeocoderProxy` in `LocationHooks`, and guarded `PasskeyHooks.hookSecurity()` on API 34+ (fixing Android 13 `IllegalAccessError` in SecurityCenter).
2. **XSecurity Network, VoLTE/VoNR Icons, Telephony, SIM Dialog, Privacy & UI Fixes (`xsecurity`):**
   - `ImsIconHooks` previously targeted only HyperOS 2–4 (`getStatusBarVolteType` / `MiuiMobileIconBinder$bind$1$1$10`), failing with `NoSuchMethodException` / `ClassNotFoundException` on HyperOS 1.0 API 33 SystemUI. Added full API 33 SystemUI support (`MiuiOperatorCustomizedPolicy#getVolteResId`/`getVonrResId`/`getMiuiOperatorConfig`, `MiuiStatusBarSignalPolicy`, `StatusBarMobileView`, `HDController`), plus Global ROM `DATA_USAGE` Control Center helper.
   - Extended `PhoneHooks` (`CarrierConfigLoaderInjector`, `MiuiImsPhoneUtils`, `MiuiPhoneUtils`) with VoNR/5G CarrierConfig keys (preserving hardware `FiveGUtils.isVoNRSupported`/`isSaSupportSlot` checks), fixed `SecurityHooks.simSuccessDialog()` (`BOOT | MAIN` process mask + `com.miui.simlock.*` superclass `onCreate` walk), shared policies in `NetworkHookPolicy`, suppressed harmless API 33 `PrivacyHooks` optional-target noise only when primary hooks succeed, and added parasitic LSPosed 2.x + SystemUI/Phone restart support in `MainActivity.kt`.

---

## 2. What Changed in `v1.0.6-thyme-a13.2` (`1.0.6.2`)

### Google Maps Location, Geocoder & Passkey Fixes (`xgoogle/`)
- **`WgsRegions.java` & `Gcj02.java`:** Added `MAINLAND_CHINA` (3,398-vertex OSM relation `270056` Mainland China + Hainan ring excluding South China Sea reefs/islands) and `inMainlandChina(lat, lng)` with `Double.isFinite` guards. Vietnam (including northern border provinces), neighboring countries, and HK/Macao/Taiwan return `Gcj02.applies == false`.
- **`TimelineHooks.java`:** Added early `!Gcj02.applies(lat, lng)` bypasses in `shifted()` and `shiftTimelinePoints()` for zero rounding/perturbation outside Mainland China.
- **`LocationHooks.java`:** Retained `ProxyLocationProvider` & `ProxyGeocodeProvider` and added Android 13 `com.android.server.location.GeocoderProxy` (`<init>`, `createAndRegister`, `create`) deoptimization.
- **`PasskeyHooks.java`:** Added `!AndroidVersionCompat.supportsCredentialManager()` guard to `hookSecurity()` and changed `MethodMatcher.addInvoke` from `helper.get(0).toString()` to `helper.get(0).getDescriptor()`.

### XSecurity Network, IMS, Telephony, SIM Dialog, Privacy & UI (`xsecurity/`)
- **`NetworkHookPolicy.java` *(new)*:** Pure-Java policy and hierarchy-reflection helpers shared across production hooks and regression tests.
- **`ImsIconHooks.java` & `XSecurityModule.java`:** Added API 33 SystemUI fallback (`getVolteResId`/`getVonrResId` via `transformVolteDrawableId`/`transformVonrDrawableId`, `showNewHD = false`, Global `StatusBarMobileView` visibility, `HDController#isVisible -> false`) alongside HyperOS 2–4 hooks, plus `installDataUsageHelper()` for Global Control Center `DATA_USAGE`.
- **`PhoneHooks.java`:** Hooked all `MiuiImsPhoneUtils.supportSecretCodeForVolteAndWfc` overloads (`()`, `(int)`, `(PersistableBundle)`), `hideVolteOptionForOperatorCustimized(int)`, optional `MiuiPhoneUtils` helpers, and populated `hide_enabled_5g_bool=false`, `vonr_enabled_bool`, `vonr_setting_visibility_bool`, `config_is_show_vonr_switch`, `config_show_vonr_icon_in_statusbar` in `updateVoLTECarrierConfig`.
- **`SecurityHooks.java` & `NetworkControlHooks.java`:** Fixed `simSuccessDialog()` process gate (`BOOT | MAIN`) and `simDialogOnCreate()` superclass walk; wired `NetworkControlHooks.isEligibleApp()` to `NetworkHookPolicy.isEligibleFirewallApp()`.
- **`PrivacyHooks.java`:** Classified `op_http` (merged into `op_https` in API 33 `SystemHelper`) and `ad_first_active` (absent in API 33 `MSA`) via `NetworkHookPolicy.formatPrivacyMissMessage()` only when `primaryHooked == true`.
- **`MainActivity.kt`, `Texts.kt`, `ExtensionTexts.kt`:** Added restart/reboot toast hints across all switches, added `com.android.systemui`, `com.android.phone`, and privacy packages to `restartApps()`, added missing-scope re-request + localized 5-language `parasiticLsposedHint` when `org.lsposed.manager` is absent, and clarified `DATA_USAGE` Control Center behavior in all 5 languages.

### Tests, Packaging, Workflows & Asset Sync
- **`tests/run_automated_tests.py`:** Fixed the empty Vietnam `if (Gcj02.applies(...))` test in `test_coordinates_and_regions()` to fail on regression, wired `tests/xgoogle/MapsLocationHotfixTest.java` and `tests/xsecurity/XSecurityNetworkHotfixTest.java` into the 14-suite verification runner (both full and `--skip-packaged` pass 14/14).
- **Version & Assets:** Bumped `build.gradle` & `module/module.prop` to `1.0.6.2` (`versionCode=148`), rebuilt `xgoogle/src/main/assets/xapps-module.zip` (35 entries), and updated `tools/package_release.py`, `.github/workflows/ci.yml`, and `.github/workflows/release.yml`.

---

## 3. Verified Compatibility & Honest Limitations

### Hardware & Automated Verification Status
- **Device / ROM:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`), HyperOS 1.0 China (`V816.0.4.0.TGACNXM`), Android 13 (API 33), `arm64-v8a`, APatch `115404` (`FolkPatch`) + Zygisk Next + LSPosed `v2.2.1` (API 102).
- **Automated Verification (`1.0.6.2`):** Clean Gradle Release/Debug build + `:app:lintVitalMi10sAndroid13Release` succeeded (`BUILD SUCCESSFUL`), and `python tests/run_automated_tests.py` (both full and `--skip-packaged`) passed **14/14 suites**, including `MapsLocationHotfixTest` (57 coordinate/boundary checks + contracts) and `XSecurityNetworkHotfixTest` (6/6 suites).
- **Live Mi 10S Verification (`5e4b5f4d`, `XApps-1.0.6.2-thyme-a13.apk`, `vc=148`, Post-Reboot + AFU — PASS):**
  - `ImsIconHooks`: Logged `legacy (API 33) global Vo/LTE and Vo/NR drawables ready` + `global VoLTE visibility ready`; `dumpsys activity service com.android.systemui` confirmed `volteId=2131236309`, `vonrId=2131236324`, `showNewHD=false`, `showVonr=true`, and `mobile_volte` `VISIBLE` on Slot 1 (Viettel 4G) and Slot 2 (Vinaphone 5G).
  - `PhoneHooks`: Logged `phone: VoLTE / VoWiFi / VoNR SIM menus ready`; `dumpsys carrier_config` confirmed `hide_enabled_5g_bool=false`, `vonr_enabled_bool=true`, `vonr_setting_visibility_bool=true`, `config_is_show_vonr_switch=true`, `config_show_vonr_icon_in_statusbar=true`, `carrier_volte_available_bool=true`.
  - `TimelineHooks`: `com.google.android.apps.maps` loaded `1.0.6.2` cleanly and received unshifted WGS-84 location from `dumpsys location`.
  - `LocationHooks` (**PARTIAL**): `NetworkLocationProvider` switched cleanly to `com.google.android.gms` (`NetworkLocationService@2`) and `GeocoderProxy` deopt ran without error; however, on Mi 10S `/system/framework/services.jar`, `LocationManagerService.onSystemThirdPartyAppsCanStart()` ART-inlining left `GeocodeProvider` bound to `com.xiaomi.metoknlp/MetokGeocodeService@1`.
  - `NetworkControlHooks`, `DATA_USAGE`, `PasskeyHooks`, `PrivacyHooks`, `GuardHooks`, `WalletPowerHooks`, `XNotify`: `per-app network controls ready`, `DATA_USAGE` (`MiuiCellularTile` `Used 3,49 GB`), `PasskeyHooks` skipped on API 33 across `system_server`/`settings`/`securitycenter` with **0 `IllegalAccessError`**, `op_http merged into op_https` (`hooks=3`), `ad_first_active absent` (`hooks=1`), `app list upload off ready`, `mDoubleClickPower=launch_QAW_wallet`, and **0 crashes / 0 ANRs** across `logcat`.

### Known Limitations & Mi 10S Caveats
- **`DATA_USAGE` Control Center Tile:** `MiuiCellularTile` in HyperOS 1.0 Control Center shows monthly data usage **only while Mobile Data is ON**.
- **VoNR Hardware Gating:** `PhoneHooks` & `ImsIconHooks` never spoof `FiveGUtils.isVoNRSupported()` or `isSaSupportSlot()`; VoNR switches and icons appear only with SA hardware + carrier VoNR support.
- **Absent Privacy Packages on Mi 10S:** `com.xiaomi.registration` (`PRIVACY_TELECOM`) and `com.miui.misightservice` (`PRIVACY_MISIGHT`) are not present on Mi 10S HyperOS 1.0 China (`V816.0.4.0.TGACNXM`).
- **`SIM_SUCCESS_DIALOG_OFF`:** Statically verified against `SecurityCenter 10.5.2`; off by default in user preferences.

---

## 4. Package Verification & SHA-256 Checksums

All release artifacts for `v1.0.6-thyme-a13.2` are built cleanly with R8 (`minSdkVersion=33`, `targetSdkVersion=36`, `compileSdkVersion=37`, `arm64-v8a`, `applicationId=io.github.leekin2.xapps`, `versionCode=148`, `versionName=1.0.6.2`):

| Artifact | Size (Bytes) | SHA-256 Checksum |
| :--- | :--- | :--- |
| **`XApps-1.0.6.2-thyme-a13.apk`** | `9,135,036` (~8.71 MiB) | `BB0F5DFB87FB52A71F512D0D1DC6FE38DA0DD2EA89898D32391F5E793F7D4CBB` |
| **`XApps-1.0.6.2-thyme-a13-debug.apk`** | `76,413,880` (~72.87 MiB) | `D61492FFACE6814A349A92A48AE3F46D69DAB75F874A374AAF37583C2350147A` |
| **`XApps-1.0.6.2-thyme-a13.zip`** | `11,357,071` (~10.83 MiB) | `47A641E54CB163B4EC4E195C7D4443DF45267D77808707E98BFA34D38A1E8018` |

```text
BB0F5DFB87FB52A71F512D0D1DC6FE38DA0DD2EA89898D32391F5E793F7D4CBB  XApps-1.0.6.2-thyme-a13.apk
D61492FFACE6814A349A92A48AE3F46D69DAB75F874A374AAF37583C2350147A  XApps-1.0.6.2-thyme-a13-debug.apk
47A641E54CB163B4EC4E195C7D4443DF45267D77808707E98BFA34D38A1E8018  XApps-1.0.6.2-thyme-a13.zip
```

---

## 5. Upgrade & Rollback Instructions

- **APK-Only Upgrade (from `v1.0.6-thyme-a13` or `v1.0.6-thyme-a13.1`):**  
  Install `XApps-1.0.6.2-thyme-a13.apk` in place (`adb install -r XApps-1.0.6.2-thyme-a13.apk` — verified identical signing certificate SHA-256 `eafa44fc...`), verify `android`, `com.android.systemui`, `com.android.phone`, `com.miui.securitycenter`, `com.google.android.apps.maps`, and `com.google.android.apps.walletnfcrel` are in LSPosed scope, and **reboot**.
- **Root Companion Module Upgrade (Magisk / KernelSU / APatch):**  
  Flash `XApps-1.0.6.2-thyme-a13.zip` directly over your existing `xapps` module and **reboot**.
- **Uninstall / Rollback:**  
  Removing the `xapps` module runs `module/uninstall.sh`, restoring backed-up keys cleanly.

---

## 6. Attribution & License

- **Original Project & Upstream Development:** **[@Leekin2](https://github.com/Leekin2)** ([Leekin2/XApps](https://github.com/Leekin2/XApps))
- **Android 13 Compatibility Port, Multi-ROM Architecture & Hotfix Modifications:** **[@thuanmazda](https://github.com/thuanmazda)**
- **License:** Distributed under the **GNU Affero General Public License v3.0 (AGPL-3.0)**. See [`LICENSE`](../LICENSE), [`NOTICE`](../NOTICE), and [`CREDITS.md`](../CREDITS.md).

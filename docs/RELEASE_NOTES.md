# Release Notes: XApps 1.0.8.2 — Stock HyperOS Signal & 4G/5G Icons + Upstream 1.0.8 (`v1.0.8.2-thyme-a13`)

**Release Title:** `XApps 1.0.8.2 — Stock HyperOS Signal & 4G/5G Icons + Upstream 1.0.8`
**Release Tag:** `v1.0.8.2-thyme-a13` (`versionName=1.0.8.2`, `versionCode=150`)
**Original Upstream:** [Leekin2/XApps](https://github.com/Leekin2/XApps) (`1.0.8`, commit `3a965b8`)
**Original Creator & Upstream Development:** [@Leekin2](https://github.com/Leekin2)
**Android 13 Port, Merge & Compatibility Modifications:** [@thuanmazda](https://github.com/thuanmazda)
**Release Date:** December 6, 2026
**License:** [GNU Affero General Public License v3.0 (AGPL-3.0)](../LICENSE)

---

## 1. Executive Summary

`v1.0.8.2-thyme-a13` (`1.0.8.2`, `versionCode=150`) builds on the clean `1.0.8.1` upstream `1.0.8` merge by integrating **stock HyperOS status bar signal bar & 4G/5G icon restoration** directly into XSecurity's **Global VoLTE / VoNR icons** (`Features.IMS_ICONS`) switch — bypassing third-party MIUI/HyperOS theme overrides strictly for mobile signal bars and 4G/5G data icons across all launchers while keeping every other applied theme element intact.

### What's New in `1.0.8.2`
- **Stock HyperOS Signal Bars & 4G/5G Icons (`ImsIconHooks` + `NetworkHookPolicy`):**
  - Hooks `android.content.res.MiuiResourcesImpl` (`loadOverlayDrawable`, `getThemeFile`, `getThemeInt`) inside `com.android.systemui` when **Global VoLTE / VoNR icons** is enabled.
  - Restores stock HyperOS drawables (`stat_sys_signal_0..5*`, `stat_sys_signal_null`, `stat_sys_signal_*_left/right`, `signal_5g*`, `signal_4g*`, `ic_4g_*`, `ic_5g_*`, `ic_lte_*`, `stat_sys_data_connected_*`) and layout values (`statusbar_signal_size`, `config_show_data_type_left_single`).
  - Preserves applied theme Wi-Fi, Bluetooth, hotspot, battery, flight mode, colors, control center, and launcher icons across all launchers and both China and Global HyperOS builds.

---

## 2. Upstream 1.0.7 / 1.0.8 Features Merged

- **XGoogle:** Hardware DSP "Hey Google" on Qualcomm HyperOS 2–4 (API 34+), independent Google system-app mount switch, Smart Cards double-press -> Google Wallet routing on HyperOS 3 (`launchMiPay`), backup/restore local state preservation, and graceful process restart.
- **XSecurity:** Kashi Security Center feature groups, charge limit (60–100%), live battery info & daily health history, crash logs, batch app actions, extended app info, sidebar clipboard history & two-column layout, game/video toolbox glass blur, per-app daily mobile data limit, enhanced keyboard toolbar, live Qualcomm GPP Super Resolution / G-FRC+ sync (hardware-gated), screenshot max quality / no crop limit, Xiaomi Flagship mode (excluding Camera/System Framework), and optional Core Patch switches (`ApkProtectionRemove`, HyperOS signature verification bypass).
- **XAod & Lock Screen Kits:** Dedicated Always-on Display panel (`com.miui.aod`) and customizable glass lock-screen/AOD kits.
- **XNotify:** Particle clear animation, live charging power & music spectrum Super Island features, HyperOS Settings entries, and Russian/Spanish/Chinese translations.

---

## 3. Android 13 (API 33) Fixes & Preserved Port Changes

### 7 API 33 Incompatibilities Fixed
1. **`CorePatchHooks.java`:** Moved API 34+ `java.lang.StackWalker` into a lazy `Api34StackWalker` holder (`Build.VERSION.SDK_INT >= 34`) with a `Thread.currentThread().getStackTrace()` fallback on API 33 (prevents `<clinit>` `NoClassDefFoundError` in `system_server`).
2. **`FlagSecureHooks.java`:** Moved API 34+ `StackWalker` into a lazy `Api34Walker` holder inside the `Build.VERSION.SDK_INT >= 34` branch, preserving all Android 13 `AndroidVersionCompat` capture guards.
3. **`CompanionInstaller.java`:** Replaced Java 15 / API 34+ `String.formatted(...)` calls with `String.format(Locale.ROOT, ...)`.
4. **`CircleTileService.java` & `LensTileService.java`:** Guarded API 34+ `TileService.startActivityAndCollapse(PendingIntent)` on `Build.VERSION.SDK_INT >= 34` with `@SuppressWarnings("deprecation") startActivityAndCollapse(Intent)` fallback on API 33.
5. **`module/customize.sh`:** Preserved `[ -n "$API" ] && [ "$API" -lt 33 ]` floor and gated HyperOS hotword pruning on HyperOS + `API < 34` so HyperOS 1.0 (API 33) remains minimized while HyperOS 2–4 (API 34+) keeps 1.0.8 hardware DSP Hey Google intact.
6. **`module/boot-completed.sh`:** Preserved `if [ "$(getprop ro.build.version.sdk)" -ge 34 ]` guard around `cmd role get-role-holders` with `dumpsys role` fallback on API 33.
7. **`PasskeyHooks.java`:** Preserved API 34+ `AndroidVersionCompat.supportsCredentialManager()` guards in `hookSystem`, `hookSettings`, and `hookSecurity` plus `helper.get(0).getDescriptor()`.

### Preserved Android 13 / Mi 10S Port & Hotfixes
- `minSdk 33`, `mi10sAndroid13` flavor, `applicationId=io.github.leekin2.xapps`, `module id=xapps`.
- XGoogle Wallet double-press (`WalletPowerPolicy`, HyperOS 1.0 `needDelayPowerKey`, 5-arg `triggerFunction`, screen-off `interceptPowerKey`, `canTurnScreenOn`, `WalletPreviewHooks.onScreenOff()`, safe disable restore, APatch `su -v` detection, parasitic LSPosed 2.x handling).
- Google Maps Mainland China + Hainan OSM relation `270056` GCJ-02 polygon (`WgsRegions`/`Gcj02`/`TimelineHooks`) and Android 13 `GeocoderProxy` deoptimization (`LocationHooks`).
- XSecurity HyperOS 1.0 API 33 `ImsIconHooks` VoLTE/VoNR drawables/visibility + Global `DATA_USAGE` helper, `PhoneHooks` 5G/VoNR CarrierConfig (hardware-gated), `SecurityHooks.simSuccessDialog` (`BOOT | MAIN` + superclass lookup), `NetworkHookPolicy`, `NetworkControlHooks`, `PrivacyHooks` optional-gap handling, and SystemUI/Phone restart coverage.

---

## 4. Verification Status & Honest Compatibility Notes

- **Build & Static Lint (`1.0.8.2`, `vc=150`):** Clean Gradle `:app:assembleMi10sAndroid13Release`, `:app:assembleMi10sAndroid13Debug`, and `:app:lintVitalMi10sAndroid13Release` succeeded (`BUILD SUCCESSFUL`).
- **Automated Regression Suite (`tests/run_automated_tests.py`):** **15/15 suites PASS** (including `XSecurityNetworkHotfixTest` `testStockSignalAndDataThemePolicy()`).
- **On-Device Mi 10S (`5e4b5f4d`, HyperOS 1.0 China, API 33) Live Verification:** Installed `XApps-1.0.8.2-thyme-a13.apk` (`vc=150`) in place and restarted `com.android.systemui`: **0 crashes** (`logcat -d -b crash` empty), `IMS icons: stock HyperOS signal & 4G/5G theme override ready`, live drawable bypass (`restored stock HyperOS signal/4G/5G drawable (stat_sys_signal_3)`), `showMobileDataTypeSingle=false`, and `app:id/mobile_volte` VISIBLE on both SIM 1 (Viettel 4G) and SIM 2 (Vinaphone 5G). `system_server` hooks (`CorePatchHooks`, `FlagSecureHooks`, power double-press) activate on next reboot.
- **API / ROM-Dependent Upstream Features:** Hardware DSP Hey Google (`trusted_hotword_dsp`), Qualcomm GPP live Super Resolution (`sync-gpp-games.sh`), Passkey CredentialManager, and newer HyperOS 2–4 AOD/Super Island/Settings targets self-gate cleanly on unsupported hardware or Android 13 without crashing host apps.

---

## 5. Package Verification & SHA-256 Checksums

All release artifacts for `v1.0.8.2-thyme-a13` are built cleanly with R8 (`minSdkVersion=33`, `targetSdkVersion=36`, `compileSdkVersion=37`, `arm64-v8a`, `applicationId=io.github.leekin2.xapps`, `versionCode=150`, `versionName=1.0.8.2`):

| Artifact | Size (Bytes) | SHA-256 Checksum |
| :--- | :--- | :--- |
| **`XApps-1.0.8.2-thyme-a13.apk`** | `9,614,708` (~9.17 MiB) | `EE3B8A6CF9A727F7742BED0E1A0D666291F9516C80FD324AF364CA1A69A652D0` |
| **`XApps-1.0.8.2-thyme-a13-debug.apk`** | `77,336,095` (~73.75 MiB) | `A1AF1BF954C81FCC089BF099DA1DCA186B2D6FB4A51014AC5E0DEDF64EA6D38E` |
| **`XApps-1.0.8.2-thyme-a13.zip`** | `11,653,102` (~11.11 MiB) | `1067856FA2306615D26A333F3AB5877F22BA117D16B8FB5F75195F6E343CF39D` |

```text
EE3B8A6CF9A727F7742BED0E1A0D666291F9516C80FD324AF364CA1A69A652D0  XApps-1.0.8.2-thyme-a13.apk
A1AF1BF954C81FCC089BF099DA1DCA186B2D6FB4A51014AC5E0DEDF64EA6D38E  XApps-1.0.8.2-thyme-a13-debug.apk
1067856FA2306615D26A333F3AB5877F22BA117D16B8FB5F75195F6E343CF39D  XApps-1.0.8.2-thyme-a13.zip
```

---

## 6. Upgrade & Rollback Instructions

- **APK-Only Upgrade (from `v1.0.6-thyme-a13*` / `v1.0.8.1-thyme-a13`):**
  Install `XApps-1.0.8.2-thyme-a13.apk` in place (`adb install -r XApps-1.0.8.2-thyme-a13.apk`), verify scopes in LSPosed, and **reboot**.
- **Root Companion Module Upgrade (Magisk / KernelSU / APatch):**
  Flash `XApps-1.0.8.2-thyme-a13.zip` directly over your existing `xapps` module and **reboot**.
- **Uninstall / Rollback:**
  Removing the `xapps` module runs `module/uninstall.sh`, restoring backed-up keys cleanly.

---

## 7. Attribution & License

- **Original Project & Upstream Development:** **[@Leekin2](https://github.com/Leekin2)** ([Leekin2/XApps](https://github.com/Leekin2/XApps))
- **Android 13 Compatibility Port, Multi-ROM Architecture & Modifications:** **[@thuanmazda](https://github.com/thuanmazda)**
- **License:** Distributed under the **GNU Affero General Public License v3.0 (AGPL-3.0)**. See [`LICENSE`](../LICENSE), [`NOTICE`](../NOTICE), and [`CREDITS.md`](../CREDITS.md).

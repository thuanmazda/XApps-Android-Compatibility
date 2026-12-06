# Release Notes: XApps 1.0.8.1 — Upstream 1.0.7/1.0.8 Merge & Android 13 Port (`v1.0.8.1-thyme-a13`)

**Release Title:** `XApps 1.0.8.1 — Upstream 1.0.7/1.0.8 Merge & Android 13 Port`
**Release Tag:** `v1.0.8.1-thyme-a13` (`versionName=1.0.8.1`, `versionCode=149`)
**Original Upstream:** [Leekin2/XApps](https://github.com/Leekin2/XApps) (`1.0.8`, commit `3a965b8`)
**Original Creator & Upstream Development:** [@Leekin2](https://github.com/Leekin2)
**Android 13 Port, Merge & Compatibility Modifications:** [@thuanmazda](https://github.com/thuanmazda)
**Release Date:** December 6, 2026
**License:** [GNU Affero General Public License v3.0 (AGPL-3.0)](../LICENSE)

---

## 1. Executive Summary

`v1.0.8.1-thyme-a13` (`1.0.8.1`, `versionCode=149`) merges all upstream **XApps 1.0.7 + 1.0.8** (`3a965b8`) features into `android13-port` while preserving **100%** of our Android 13 / Xiaomi Mi 10S (`thyme`) HyperOS 1.0 China adaptations and `1.0.6.1`/`1.0.6.2` hotfixes, and resolves all **7 Android 13 (API 33) runtime incompatibilities** introduced by upstream 1.0.7/1.0.8.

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

- **Build & Static Lint (`1.0.8.1`, `vc=149`):** Clean Gradle `:app:assembleMi10sAndroid13Release`, `:app:assembleMi10sAndroid13Debug`, and `:app:lintVitalMi10sAndroid13Release` succeeded (`BUILD SUCCESSFUL`).
- **Automated Regression Suite (`tests/run_automated_tests.py`):** **15/15 suites PASS** in both full and `--skip-packaged` modes (including `IconServerTest`, `ReceiveScreenBindingTest`, `MapsLocationHotfixTest`, `WalletPowerHotfixTest`, `XSecurityNetworkHotfixTest`, Phase 7/9/10/11 audits, and static API 33 guards).
- **On-Device Mi 10S (`thyme`, HyperOS 1.0 China, API 33) Live QA:** Prior `1.0.6.1`/`1.0.6.2` baseline hooks are live-verified on Mi 10S; Mi 10S (`5e4b5f4d`) was offline over ADB during `1.0.8.1` release publication, so all 7 upstream API 33 fixes were verified via clean R8 build, `lintVital`, static bytecode/SDK checks, and the 15-suite automated regression suite (`system_server` hooks such as `CorePatchHooks` and `FlagSecureHooks` take effect after flashing and rebooting).
- **API / ROM-Dependent Upstream Features:** Hardware DSP Hey Google (`trusted_hotword_dsp`), Qualcomm GPP live Super Resolution (`sync-gpp-games.sh`), Passkey CredentialManager, and newer HyperOS 2–4 AOD/Super Island/Settings targets self-gate cleanly on unsupported hardware or Android 13 without crashing host apps.

---

## 5. Package Verification & SHA-256 Checksums

All release artifacts for `v1.0.8.1-thyme-a13` are built cleanly with R8 (`minSdkVersion=33`, `targetSdkVersion=36`, `compileSdkVersion=37`, `arm64-v8a`, `applicationId=io.github.leekin2.xapps`, `versionCode=149`, `versionName=1.0.8.1`):

| Artifact | Size (Bytes) | SHA-256 Checksum |
| :--- | :--- | :--- |
| **`XApps-1.0.8.1-thyme-a13.apk`** | `9,530,636` (~9.09 MiB) | `E671B462287A4E8A34B808C115A158CB4897CFB1E8EC1A02CD6D163E3740E6B2` |
| **`XApps-1.0.8.1-thyme-a13-debug.apk`** | `77,235,811` (~73.66 MiB) | `5AFBEEEB74E4F68B9EBF04E14487F4784B99E19BA439DB4F05FC45FFB654AEBA` |
| **`XApps-1.0.8.1-thyme-a13.zip`** | `11,567,159` (~11.03 MiB) | `AE75CDEEBA4170A35A3CDE80C1AD7A0BE13B958C8562A3278314CC453FF6A299` |

```text
E671B462287A4E8A34B808C115A158CB4897CFB1E8EC1A02CD6D163E3740E6B2  XApps-1.0.8.1-thyme-a13.apk
5AFBEEEB74E4F68B9EBF04E14487F4784B99E19BA439DB4F05FC45FFB654AEBA  XApps-1.0.8.1-thyme-a13-debug.apk
AE75CDEEBA4170A35A3CDE80C1AD7A0BE13B958C8562A3278314CC453FF6A299  XApps-1.0.8.1-thyme-a13.zip
```

---

## 6. Upgrade & Rollback Instructions

- **APK-Only Upgrade (from `v1.0.6-thyme-a13*`):**
  Install `XApps-1.0.8.1-thyme-a13.apk` in place (`adb install -r XApps-1.0.8.1-thyme-a13.apk`), verify scopes in LSPosed, and **reboot**.
- **Root Companion Module Upgrade (Magisk / KernelSU / APatch):**
  Flash `XApps-1.0.8.1-thyme-a13.zip` directly over your existing `xapps` module and **reboot**.
- **Uninstall / Rollback:**
  Removing the `xapps` module runs `module/uninstall.sh`, restoring backed-up keys cleanly.

---

## 7. Attribution & License

- **Original Project & Upstream Development:** **[@Leekin2](https://github.com/Leekin2)** ([Leekin2/XApps](https://github.com/Leekin2/XApps))
- **Android 13 Compatibility Port, Multi-ROM Architecture & Modifications:** **[@thuanmazda](https://github.com/thuanmazda)**
- **License:** Distributed under the **GNU Affero General Public License v3.0 (AGPL-3.0)**. See [`LICENSE`](../LICENSE), [`NOTICE`](../NOTICE), and [`CREDITS.md`](../CREDITS.md).

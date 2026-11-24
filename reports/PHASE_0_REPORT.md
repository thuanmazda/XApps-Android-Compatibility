# Phase 0 Technical Report: Workspace & Baseline Architecture Analysis

**Project:** XApps Android 13 Compatibility Port  
**Target Device:** Xiaomi Mi 10S (`thyme`)  
**Target OS:** Xiaomi HyperOS 1.0 China (ROM V816.0.4.0.TGACNXM)  
**Target Android Version:** Android 13 / API 33 (`Tiramisu`)  
**Upstream:** [Leekin2/XApps](https://github.com/Leekin2/XApps) (v1.0.6, Commit `e68b002`)  
**Port Branch:** `android-13-port`  
**License:** AGPL-3.0 (Strictly preserved)  
**Date:** 2026-11-24  

---

## 1. Executive Summary

Phase 0 establishes the engineering baseline for porting XApps to the Xiaomi Mi 10S running Android 13 HyperOS 1.0 China ROM. Upstream XApps is currently designed exclusively for Android 15+ (API 35+), with `minSdk 35` enforced across all Gradle modules. The porting objective is to enable full compatibility for Android 13 (API 33) on `thyme` while preserving upstream features, stability, modular architecture, and root/LSPosed hook integrity.

---

## 2. Target Device & ROM Specifications

| Property | Value |
|---|---|
| **Device Model** | Xiaomi Mi 10S |
| **Device Codename** | `thyme` |
| **SoC** | Qualcomm Snapdragon 870 5G (SM8250-AC) |
| **CPU Architecture** | 64-bit ARMv8.2-A (`arm64-v8a`) |
| **DSP / NPU** | Qualcomm Hexagon 698 DSP (`HEXAGON_WIDEBAND` hotword architecture) |
| **ROM Version** | HyperOS 1.0 China Stable (`V816.0.4.0.TGACNXM`) |
| **Base Android Version** | Android 13 (API level 33) |
| **Root Environment** | KernelSU / APatch / Magisk |
| **Hooking Framework** | LSPosed (libxposed API 102) |

---

## 3. Upstream Architecture Decomposition

The upstream XApps repository is structured into modular components:

1. **`app` (`io.github.leekin2.xapps`)**:
   - The master user application and unified LSPosed module entry (`XAppsModule`).
   - Dynamically delegates lifecycle callbacks (`onModuleLoaded`, `onSystemServerStarting`, `onPackageReady`) to sub-modules via `XposedModule.attachFramework()`.
   - Independent sub-module switches managed via `XposedProvider` remote SharedPreferences (`Parts.GOOGLE`, `Parts.SECURITY`, `Parts.NOTIFY`).

2. **`common` (`io.github.leekin2.xapps.common`)**:
   - Core IPC and shared utilities (`ServiceHub.java`).
   - Inter-process communication across target apps and LSPosed daemon.

3. **`xgoogle` (`io.github.leekin2.xgoogle`)**:
   - Google Assistant / Gemini power-button integration, Circle to Search, Lens integration, Live Translate.
   - GMS China region restriction removal, Google Calendar sync adapter, Android Auto priv-app permissions.
   - Hotword enrollment hooks (`OkGoogleHotwordCompatibilityHooker`).
   - Bytecode analysis via `DexKit` 2.3.0 for dynamic symbol resolution in obfuscated APKs.

4. **`xsecurity` (`io.github.leekin2.xsecurity`)**:
   - Xiaomi Security app unlocks, Game Turbo enhancements, battery health, VoLTE/VoNR icon tweaks.
   - Xiaomi Find Device fix (`com.xiaomi.finddevice`) with geocoding correction, route redirection to Google Maps, and Google Maps layer integration.
   - Extend Unlock (Smart Lock) tracking Android trust state.
   - Screen-off video audio playback shortcut in video toolbox.
   - Status bar clock seconds and notification vibration customizations.

5. **`xnotify` (`io.github.leekin2.xnotify`)**:
   - Cross-device notification synchronization between Xiaomi phones and tablets via `com.milink.service`.
   - Interconnectivity heads-up pop-ups and universal quick reply box.

6. **`module` (Root Module Overlay & Scripts)**:
   - Systemless module for KernelSU / Magisk / APatch.
   - Scripts: `customize.sh`, `boot-completed.sh`, `post-fs-data.sh`, `service.sh`, `grant-google.sh`, `mount-google.sh`.
   - System priv-app overlays, permissions (`/system/product/etc/permissions/`), and sysconfig configs.
   - Calendar sync adapter APK and Hotword enrollment APKs.

---

## 4. Key Gaps & Incompatibilities Identified for Android 13 (API 33)

1. **SDK Version Gating**:
   - Upstream enforces `minSdk 35` and `compileSdk release(37)`.
   - Android 13 is API 33. All build definitions must allow `minSdk 33`.

2. **HyperOS 1.0 (Android 13) vs HyperOS 2.0 (Android 15) Framework Differences**:
   - HyperOS 1.0 China on Android 13 retains legacy MIUI/HyperOS class hierarchies in `miui.os.Build`, `com.miui.securitycenter`, `com.miui.securityadd`, and `com.android.systemui`.
   - System service interfaces (e.g. `TrustManager`, `KeyguardManager`, `StatusBarManagerService`) differ between Android 13 and Android 15.
   - Broadcast receiver flags (`RECEIVER_EXPORTED` introduced in API 33; needs verification of usage).

3. **Snapdragon 870 Hotword Architecture**:
   - `thyme` uses Qualcomm Hexagon 698 DSP, requiring Hexagon wideband hotword enrollment stubs compatible with Android 13 sound trigger HAL / audio server.

4. **Module Packaging**:
   - Product partition structure (`/system/product/`) and permission XML layouts must adhere to Android 13 priv-app permission enforcement.

---

## 5. Phase 0 Exit Criteria Verification

- [x] Workspace initialized and verified (`C:\Users\nmthu\Downloads\XAppsFork`).
- [x] Upstream repository cloned and verified.
- [x] Dedicated port branch created: `android-13-port`.
- [x] Build toolchain baseline verified (Gradle 9.3.1, Java 21 OpenJDK, Android SDK).
- [x] Architecture and module boundaries mapped.
- [x] Target device characteristics documented (`thyme`, Android 13 / API 33, ROM V816.0.4.0.TGACNXM).
- [x] Phase 0 Technical Report generated.

**Status:** Phase 0 complete. Proceeding to Phase 1.

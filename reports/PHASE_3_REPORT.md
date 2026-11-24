# Phase 3 Technical Report: Compatibility Adapters & Capability Isolation

**Project:** XApps Android 13 Compatibility Port  
**Target Device:** Xiaomi Mi 10S (`thyme`)  
**Target OS:** HyperOS 1.0 China (`V816.0.4.0.TGACNXM`) / Android 13 (API 33)  
**Port Branch:** `android-13-port`  
**Date:** 2026-11-24  

---

## 1. Executive Summary

Phase 3 implemented the structural SDK adjustments, capability detection, and API-level guards required to enable XApps to run natively on Android 13 (API 33) without sacrificing Android 14+ or Android 15+ capabilities when run on newer systems. All modules were recompiled with `minSdk 33` and validated against the Android toolchain.

---

## 2. Implemented Modifications & Compatibility Adapters

### 2.1 SDK Version Alignment
- **`library.gradle`**:
  - Modified `android.defaultConfig.minSdk` from `35` to `33`.
  - Ensures all modular libraries (`:common`, `:xgoogle`, `:xsecurity`, `:xnotify`) target API level 33 as their minimum supported SDK.
- **`app/build.gradle`**:
  - Modified `android.defaultConfig.minSdk` from `35` to `33`.
  - Preserved `targetSdk 36` and `compileSdk release(37)` with D8 desugaring.

### 2.2 Root Module Installer Gate Alignment
- **`module/customize.sh`**:
  - Lowered minimum API gate:
    ```sh
    if [ "$API" -lt 33 ]; then
        abort "! Android 13 or newer is required (this device: API $API)"
    fi
    ```
  - Allows installation on `thyme` (HyperOS 1.0 China, Android 13, API 33).

### 2.3 Passkey & Credentials Capability Guard
- **`xgoogle/src/main/java/io/github/leekin2/xgoogle/PasskeyHooks.java`**:
  - Added dynamic API level guard in `hookSystem()`:
    ```java
    if (android.os.Build.VERSION.SDK_INT < 34) {
        hooks.info("PASSKEY: system credentials service requires Android 14+ (skipped on Android 13)");
        return;
    }
    ```
  - Prevents non-existent `com.android.server.credentials.RequestSession` from throwing `ClassNotFoundException` in `system_server` on Android 13.

---

## 3. Build Verification & Regression Testing

- **Task Invocation:** `.\gradlew.bat assembleDebug`
- **Build Status:** **SUCCESS** in 2m 38s
- **D8 Desugaring:** Successfully processed Java 17 bytecode, records, and pattern matching constructs down to API 33.
- **Manifest Merger:** Validated clean merge with `minSdk 33` across all modules.

---

## 4. Phase 3 Exit Criteria Verification

- [x] `minSdk` lowered to `33` across all modules.
- [x] Installer script (`customize.sh`) updated to allow API 33.
- [x] Dynamic SDK guards implemented for Android 14+ specific APIs.
- [x] Clean compilation verified via `assembleDebug`.
- [x] Phase 3 Technical Report documented.

**Status:** Phase 3 complete. Proceeding to Phase 4 (Module Adaptation: XGoogle, XSecurity, XNotify).

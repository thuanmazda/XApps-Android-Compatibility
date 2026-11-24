# Phase 5 Technical Report: Build Verification & Artifact Compilation

**Project:** XApps Android 13 Compatibility Port  
**Target Device:** Xiaomi Mi 10S (`thyme`)  
**Target OS:** HyperOS 1.0 China (`V816.0.4.0.TGACNXM`) / Android 13 (API 33)  
**Port Branch:** `android-13-port`  
**Date:** 2026-11-24  

---

## 1. Executive Summary

Phase 5 executed the end-to-end production compilation of the ported XApps project. The build pipeline completed full R8 code optimization, resource shrinking, ProGuard rule application, asset embedding, and root module packaging. Both the standalone release APK (`XApps-1.0.6-thyme-a13.apk`) and the flashable Magisk/KernelSU root module ZIP (`XApps-1.0.6-thyme-a13.zip`) were produced and verified against Android 13 specifications.

---

## 2. Compilation & Packaging Workflow

### 2.1 Asset Repackaging
- Repackaged `module/` (incorporating Android 13 API 33 compatibility gate in `customize.sh`) into `xgoogle/src/main/assets/xapps-module.zip` (4,800,719 bytes).
- Ensures that the app's internal module installer/updater serves the Android 13 compatible module directly from APK assets.

### 2.2 Release Build Execution (`assembleRelease`)
- **Invocation:** `.\gradlew.bat assembleRelease`
- **Actionable Tasks:** 212 tasks evaluated, 208 executed
- **Duration:** 4m 10s
- **Status:** **BUILD SUCCESSFUL**
- **Optimizations Applied:**
  - R8 Full Mode minification
  - Android resource shrinking
  - D8 desugaring of Java 17 constructs (records, pattern matching, method handles) down to API 33
  - DexKit 2.3.0 and AndroidX native libraries packaged for `arm64-v8a`
- **Output:** `app/build/outputs/apk/release/app-release.apk` (9,153,092 bytes, ~9.15 MB down from 76.2 MB debug APK)

### 2.3 Flashable Root Module Packaging
- Merged the release APK into the root module zip as `xapps.apk`.
- Retained all systemless overlays (`/system/product/` permissions, framework jars, priv-app stubs, and calendar sync adapter).
- Generated: `XApps-1.0.6-thyme-a13.zip` (11,557,269 bytes).

---

## 3. Binary & Package Verification

Binary inspection using Android SDK `aapt` confirmed:
- **Package Name:** `io.github.leekin2.xapps`
- **Version Code:** `146`
- **Version Name:** `1.0.6`
- **`sdkVersion` (minSdk):** `33` (Android 13)
- **`targetSdkVersion`:** `36`
- **`compileSdkVersion`:** `37`
- **Native Architecture (`native-code`):** `arm64-v8a` (matching Snapdragon 870 on `thyme`)
- **Internal `customize.sh` Gate:** Verified `[ "$API" -lt 33 ]`

---

## 4. Phase 5 Exit Criteria Verification

- [x] Full release compilation (`assembleRelease`) executed cleanly with R8 optimization.
- [x] Release APK produced and binary metadata verified (`minSdk: 33`, `arm64-v8a`).
- [x] Flashable root module ZIP assembled with updated installer scripts and release APK.
- [x] Zero compilation errors across all modules.
- [x] Phase 5 Technical Report documented.

**Status:** Phase 5 complete. Proceeding to Phase 6 (Automated Testing & Stability Verification).

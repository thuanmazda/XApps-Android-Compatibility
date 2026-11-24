# Phase 6 Report — Release Build Generation & Integrity Verification

**Target Device:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Operating System:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Android Platform Baseline:** Android 13 / API 33 (`Tiramisu`)  
**Architecture:** `arm64-v8a` (Qualcomm Snapdragon 870 5G)  
**Build Variant:** `mi10sAndroid13Release`  
**Status:** **SUCCESS / COMPLETE**  

---

## 1. Executive Summary

Phase 6 completes the reproducible release packaging, compilation, and cryptographic verification of the XApps Android 13 port for the Xiaomi Mi 10S.

The build was compiled with the Android Gradle Plugin 8.7.3 toolchain under OpenJDK 21 (JBR 21.0.7), producing optimized, R8-minified production binaries:
1. **Standalone LSPosed APK:** `XApps-1.0.6-thyme-a13.apk` (9,153,092 bytes)
2. **Unified Magisk / KernelSU / APatch Root Module:** `XApps-1.0.6-thyme-a13.zip` (11,410,636 bytes)

Both artifacts were subjected to comprehensive structure, signature, bytecode, and automated regression testing, achieving a 100% pass rate.

---

## 2. Release Artifact Inventory & Checksums

| Artifact File | Format / Purpose | File Size (Bytes) | SHA-256 Checksum |
| :--- | :--- | :--- | :--- |
| **`XApps-1.0.6-thyme-a13.apk`** | Standalone Android Application & LSPosed Module | 9,153,092 | `F7DD7C0EF78B10AED0D7C479EB3880670A2922664BB10FC1B5F0C8D07964FB66` |
| **`XApps-1.0.6-thyme-a13.zip`** | Flashable Root Module (Magisk / KernelSU / APatch) | 11,410,636 | `A9BD56D027CA30CFBC318FE251E868CAF49520AD9326FCB676EE3A162D1EFA09` |

The official cryptographic hash file has been generated and validated: `SHA256SUMS.txt`.

---

## 3. Build & Toolchain Specification

- **Gradle Version:** Gradle 9.3.1
- **Android Gradle Plugin (AGP):** 8.7.3
- **Java Development Kit:** OpenJDK 21.0.7 (JetBrains s.r.o.)
- **Compile SDK:** 36 (Android 16 Vanilla Ice Cream extension baseline)
- **Target SDK:** 36 (forward compatibility runtime baseline)
- **Min SDK:** 33 (Android 13 Tiramisu hardware baseline for Mi 10S HyperOS 1.0)
- **Minification & Optimization:** R8 full optimization enabled with consumer proguard rules
- **Native ABI Configuration:** `arm64-v8a` only (32-bit legacy ABIs stripped to reduce bloat)
- **Native Libraries:** `lib/arm64-v8a/libdexkit.so` (DexKit runtime hook resolver)

---

## 4. Package Structure & Verification

### 4.1 Standalone APK (`XApps-1.0.6-thyme-a13.apk`)
- **Manifest:** Verified containing `xposedmodule=true`, `xposedminversion=93`, and `xposedscope` definitions (`android`, `com.android.systemui`, `com.android.settings`, `com.miui.securitycenter`, `com.milink.service`, etc.).
- **Bytecode Integrity:** Single optimized `classes.dex` with all sub-modules integrated (`xgoogle`, `xsecurity`, `xnotify`, `common`).
- **Native Library:** `lib/arm64-v8a/libdexkit.so` verified and loadable.
- **Resources:** Localized string tables for English (`en`), Chinese (`zh`), Turkish (`tr`), Russian (`ru`), and Spanish (`es`).

### 4.2 Flashable Root Module (`XApps-1.0.6-thyme-a13.zip`)
- **Installer Environment:** Compatible with Magisk v24+, KernelSU v0.6+, and APatch v0.10+.
- **Install Script (`customize.sh`):**
  - Enforces Android 13 baseline gate: `if [ "$API" -lt 33 ]; then abort "! This module requires Android 13+ (API 33+)"; fi`.
  - Performs device architecture check: `if [ "$ARCH" != "arm64" ]; then abort "! arm64-v8a required"; fi`.
  - Installs bundled `xapps.apk` directly to `/data/app` or Magisk priv-app overlay without requiring manual user extraction.
- **System Priv-App Overlays:**
  - `system/product/priv-app/AndroidAutoStub/AndroidAutoStub.apk`
  - `system/product/priv-app/HotwordEnrollmentXGoogle/HotwordEnrollmentXGoogleHEX.apk`
  - `system/product/priv-app/HotwordEnrollmentYGoogle/HotwordEnrollmentYGoogleHEX.apk`
- **System Configs & Permissions:**
  - `system/product/etc/permissions/` (10 privilege grants for Google Services, Android Auto, soundtrigger).
  - `system/product/etc/sysconfig/` (cable migration and device configuration).
  - `system/product/framework/com.android.hotwordenrollment.common.util.jar`.

---

## 5. Automated Regression Test Status

Execution of `tests/run_automated_tests.py` against the release artifacts:
- **Test 1 (XML Permissions & Sysconfigs):** PASS (10 files verified)
- **Test 2 (Release ZIP & APK Structure):** PASS (Checksums and dex/so files verified)
- **Test 3 (ReceiveScreenBinding):** PASS (MiLink 18.x notification manager register verified)
- **Test 4 (Coordinates & WGS Polygon):** PASS (Gcj02 transform and HK/TW/MO boundaries verified)
- **Test 5 (Shell Script Syntax & Permissions):** PASS (12 root module scripts syntax-checked)
- **Test 6 (Android 13 SDK Guards):** PASS (minSdk 33 and Passkey runtime guards verified)
- **Test 7 (Hook Validation Suite):** PASS (Phase 2 reflection & LSPosed hooks verified)
- **Test 8 (XGoogle Feature Suite):** PASS (Phase 3 Google Assistant, Lens, SoundTrigger verified)
- **Test 9 (XSecurity Feature Suite):** PASS (Phase 4 SecurityCenter, Battery, IMS, FindDevice verified)
- **Test 10 (XNotify Feature Suite):** PASS (Phase 5 Forwarding, Reply, AppCatalog, IconServer verified)

**Result:** **10/10 test suites passed (100% pass rate).**

---

## 6. Exit Criteria & Next Phase

All criteria for Phase 6 are satisfied:
- Production binaries built and cryptographically verified.
- Autonomous progression to **Phase 7 — Comprehensive Documentation & Handover Preparation**.

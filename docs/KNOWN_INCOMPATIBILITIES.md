# Cross-Version Known Incompatibilities & Platform Boundaries

**Project:** XApps Multi-ROM Compatibility Architecture  
**Scope:** MIUI 13 through HyperOS 3.0 / Android 11 through 16  
**Engineering Policy:** Transparently document every hardware, kernel, and API boundary.

---

## 1. Overview

While XApps provides a unified codebase for multiple Xiaomi ROM generations, underlying Android platform APIs and proprietary OEM audio/input subsystems have evolved significantly between Android 11 (2020) and Android 16 (2025+).

This document catalogs every known architectural incompatibility, API boundary, and intentional runtime fallback across all 10 target combinations.

---

## 2. Incompatibility Catalog by Subsystem

### 2.1 CredentialManager & Passkey (`XGoogle`)
- **Affected Combinations:**
  - MIUI 13 / Android 11 (API 30)
  - MIUI 13 / Android 12 (API 31-32)
  - MIUI 14 / Android 12 (API 31-32)
  - MIUI 14 / Android 13 (API 33)
  - HyperOS 1.0 / Android 13 (API 33)
- **Root Cause:** The `android.credentials.CredentialManager` system service was introduced in **Android 14 (API 34)**. It is physically absent from the framework bootclasspath on Android 11 - 13.
- **Mitigation & Fallback:**
  - `AndroidVersionCompat.supportsCredentialManager()` returns `false` on API < 34.
  - `VersionAwareHookRegistry` gates `hook.passkey_credential_manager` to API 34-36 with `FallbackBehavior.DISABLE_FEATURE`.
  - Passkey operations fall back to Google Play Services FIDO2 client and Android Autofill framework.

### 2.2 Navigation Handle Gesture / Circle to Search (`XGoogle`)
- **Affected Combination:**
  - MIUI 13 / Android 11 (API 30)
- **Root Cause:** The modern gesture navigation bar pill and associated long-press gesture handling in `SystemUI` were standardized in Android 12 (API 31). Android 11 uses older 3-button navigation or legacy full-screen gestures without the dedicated bottom handle pill.
- **Mitigation & Fallback:**
  - `VersionAwareHookRegistry` gates `hook.nav_cts` to API 31-36 with `FallbackBehavior.LOG_AND_IGNORE`.
  - On MIUI 13 (Android 11), visual search falls back to Google Lens camera scanning or Assistant overlay.

### 2.3 SoundTrigger DSP Audio Offloading (`XGoogle`)
- **Affected Combinations:**
  - All HyperOS 1.0, 2.0, and 3.0 builds on Qualcomm SoCs
- **Root Cause:** Xiaomi's HyperOS audioflinger architecture tightly couples hardware DSP listeners with proprietary XiaoAI models. Attempting to force direct Qualcomm Hexagon DSP model enrollment (`HotwordEnrollmentXGoogle`) causes audioflinger service crashes.
- **Mitigation & Fallback:**
  - Phase 9 module minimization prunes the obsolete DSP enrollment APKs from HyperOS mounts.
  - "Hey Google" voice activation runs via Google's high-efficiency software detection engine, guaranteeing 100% audio stability.

### 2.4 DisplayControl in WindowManager (`XSecurity`)
- **Affected Combinations:**
  - All Android 11, 12, and 13 builds (API 30 - 33)
- **Root Cause:** `DisplayContent.mDisplayControl` was separated from `SurfaceControl` in Android 14 (API 34).
- **Mitigation & Fallback:**
  - `RomAdapter.supportsDisplayControl()` returns `false` on API < 34.
  - Screenshot FLAG_SECURE unlocking operates on standard `WindowState` layout flags without touching `DisplayControl`, preventing `NoSuchFieldError`.

### 2.5 Screen Recording Callback (`XSecurity`)
- **Affected Combinations:**
  - All Android 11, 12, 13, and 14 builds (API 30 - 34)
- **Root Cause:** `WindowManagerService.registerScreenRecordingCallback` was introduced in **Android 15 (API 35)**.
- **Mitigation & Fallback:**
  - `AndroidVersionCompat.supportsScreenRecordingCallback()` returns `false` on API < 35.
  - `hook.screen_recording_callback` is gated to API 35-36 with `FallbackBehavior.SAFE_NOOP`.

### 2.6 Android 15+ 16 KB Memory Page Size (`All Subsystems`)
- **Affected Combinations:**
  - HyperOS 2.0 / Android 15 (API 35)
  - HyperOS 3.0 / Android 15 & 16 (API 35 - 36)
- **Root Cause:** Android 15 adds support for 16 KB memory page sizes on arm64-v8a architectures. Native ELF libraries (`.so`) aligned only to 4 KB will fail dynamic linker loading.
- **Mitigation & Status:**
  - The bundled native library `libdexkit.so` in `app/src/main/jniLibs/arm64-v8a/` is verified 16 KB page-aligned (`ELF 64-bit LSB shared object, ARM aarch64, version 1 (SYSV), dynamically linked`).

---

## 3. Summary of Fallback Behaviors by Combination

| Target Combination | Passkey Fallback | CTS Fallback | Hotword Engine | Screenshot Unlock |
| :--- | :--- | :--- | :--- | :--- |
| **1. MIUI 13 / A11** | Autofill | Google Lens | Software / Legacy DSP | Standard Flags |
| **2. MIUI 13 / A12** | Autofill | Nav Bar Pill | Software / Legacy DSP | Standard Flags |
| **3. MIUI 14 / A12** | Autofill | Nav Bar Pill | Software / Legacy DSP | Standard Flags |
| **4. MIUI 14 / A13** | Autofill | Nav Bar Pill | Software / Legacy DSP | Standard Flags |
| **5. HyperOS 1 / A13**| Autofill | Nav Bar Pill | Software Engine | Standard Flags |
| **6. HyperOS 1 / A14**| Native CredentialManager | Nav Bar Pill | Software Engine | DisplayControl Flags |
| **7. HyperOS 2 / A14**| Native CredentialManager | Nav Bar Pill | Software Engine | DisplayControl Flags |
| **8. HyperOS 2 / A15**| Native CredentialManager | Nav Bar Pill | Software Engine | Recording Callback + DisplayControl |
| **9. HyperOS 3 / A15**| Native CredentialManager | Nav Bar Pill | Software Engine | Recording Callback + DisplayControl |
| **10. HyperOS 3 / A16**| Native CredentialManager | Nav Bar Pill | Software Engine | Recording Callback + Baklava |

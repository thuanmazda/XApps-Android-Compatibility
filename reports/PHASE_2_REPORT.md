# Phase 2 Technical Report: Deep Source Code & API Analysis for Android 13 (API 33)

**Project:** XApps Android 13 Compatibility Port  
**Target Device:** Xiaomi Mi 10S (`thyme`)  
**Target OS:** HyperOS 1.0 China (`V816.0.4.0.TGACNXM`) / Android 13 (API 33)  
**Port Branch:** `android-13-port`  
**Date:** 2026-11-24  

---

## 1. Executive Summary

Phase 2 completed an exhaustive audit of all source code across `app`, `common`, `xgoogle`, `xsecurity`, `xnotify`, and `module/` packaging scripts. The investigation examined every framework hook, reflective lookup, DexKit pattern search, and Android API level requirement against Android 13 (API 33) and Xiaomi HyperOS 1.0 China ROM.

The findings confirm that the core hook architecture is exceptionally well designed with defensive programming and graceful degradation. However, several hard barriers and version-specific code paths must be adapted in Phase 3 and Phase 4 to ensure flawless execution on Android 13.

---

## 2. API Level Gating & Build Configuration Analysis

| Component / File | Upstream Setting | Target Setting (Android 13) | Impact / Action Required |
|---|---|---|---|
| `library.gradle` | `minSdk 35` | `minSdk 33` | Change `minSdk` to 33 to allow APK and AAR installation on Android 13. |
| `app/build.gradle` | `minSdk 35` | `minSdk 33` | Change `minSdk` to 33 in `defaultConfig`. |
| `module/customize.sh` | `if [ "$API" -lt 35 ]; then abort ...` | `if [ "$API" -lt 33 ]; then abort ...` | Change check to allow flashing on API 33 (`thyme` on HyperOS 1.0). |
| `README.md` | Stated requirement: Android 15+ | Document Android 13 port details | Update documentation for the port branch. |

---

## 3. Module-by-Module API & Framework Compatibility Matrix

### 3.1 `xgoogle` Module

| Feature / Class | API Level Introduced | Android 13 (API 33) Behavior | Compatibility Assessment & Adaptation Plan |
|---|---|---|---|
| **Power Button to Google Assistant** (`PowerKeyAssistantHooks`) | Android 12+ / HyperOS | Fully compatible. Checks `MiuiSingleKeyRule` and `PowerKeyRule`. | **Compatible**. Defensively watches assistant preference changes. |
| **Circle to Search** (`ContextualSearchHooks`) | Android 14/15 | `ContextualSearchManagerService` absent on API 33. | **Compatible via fallback**. Code checks `findClassIfExists` and safely skips if absent. Alternative tiles (`CircleTileService`) provide immediate activation. |
| **Ok Google Hotword Hooker** (`OkGoogleHotwordCompatibilityHooker`) | Android 12+ | Supported on API 33. Targets `PermissionManagerService`/`PermissionManagerServiceImpl`. | **Compatible**. Injects verified permission grant for hotword detection. |
| **Signal Model Adapter** (`SignalModelHooks`) | Android 11+ | Supported. Reflects on `SoundTriggerHelper.startKeyphraseRecognition`. | **Compatible**. Safely falls back if signature varies. |
| **Passkey & Credentials** (`PasskeyHooks`) | Android 14 (API 34) | `com.android.server.credentials.RequestSession` absent in system_server on Android 13. | **Requires Adapter Guard**. Add `Build.VERSION.SDK_INT >= 34` check in `hookSystem()` to avoid useless reflection error logs in `system_server`. |
| **Location Accuracy** (`LocationHooks`) | Android 12+ | Supported. Reflects on `CurrentUserServiceSupplier.createFromConfig`. | **Compatible**. Safely catches `Throwable` if ROM provider differs. |
| **Photos Unlimited & DCIM** (`PhotosUnlimitedHooks`, `PhotosFolderHooks`) | Android 8+ | Supported. Uses Build spoofing and MediaProvider hooks. | **Compatible**. |
| **Android Auto Stub** (`systemize-aa.sh`, `AndroidAutoStub.apk`) | Android 10+ | Supported on Android 13. | **Compatible**. Automatically discovers and updates privapp permissions. |

### 3.2 `xsecurity` Module

| Feature / Class | API Level Introduced | Android 13 (API 33) Behavior | Compatibility Assessment & Adaptation Plan |
|---|---|---|---|
| **Flag Secure / Screen Capture** (`FlagSecureHooks`) | Varied (API 33-35) | Already contains version branches: `Build.VERSION.SDK_INT >= 35` and `>= UPSIDE_DOWN_CAKE` (34). | **Fully Compatible**. On API 33, hooks `WindowState`, `ScreenCapture`, `ScreenshotHardwareBuffer`, `DisplayControl`, `VirtualDisplayAdapter`. |
| **Extend Unlock (Smart Lock)** (`ExtendUnlockHooks`) | Android 5.0+ | KeyguardUpdateMonitor implements `TrustManager$TrustListener` on HyperOS 1.0. | **Compatible**. Bridges missing registration in Keyguard. |
| **Clock Seconds** (`ClockSecondsHooks`) | MIUI 12+ | `com.android.systemui.statusbar.views.MiuiClock` exists on HyperOS 1.0. | **Compatible**. Formats text with `:ss` on the main thread. |
| **Lockscreen PIN Scramble** (`LockscreenPinHooks`) | Android 12+ | KeyguardPINView and NumPadKey exist on HyperOS 1.0. | **Compatible**. Shuffles keypad layout without touching verification. |
| **Find Device Fix & Google Map Layer** (`FindDeviceHooks`, `GoogleMapLayer`) | Android 13 (API 33) | `Geocoder.getFromLocation(double, double, int, GeocodeListener)` is API 33+. | **Compatible**. Fully supported on Android 13. Map tile composing operates independently. |
| **Video Sound with Screen Off** (`ToolboxHooks`, `SecurityBehaviorHooks`) | HyperOS 1.0 / MIUI | Supported on HyperOS 1.0. Uses DexTargets to resolve `GridFunctionData`. | **Compatible**. |
| **Core Patch** (`CorePatchHooks`, `ApkIntegrityHooks`) | Android 13 | Supports `ApkSignatureVerifier$SigningDetailsWithDigests` (API 33). | **Compatible**. Disables downgrade and signature verification safely. |
| **IMS / VoLTE Icons & Menus** (`ImsIconHooks`, `PhoneHooks`) | HyperOS 1.0 | Supported. Bridges `MiuiOperatorCustomizedPolicy` drawables. | **Compatible**. |

### 3.3 `xnotify` Module

| Feature / Class | API Level Introduced | Android 13 (API 33) Behavior | Compatibility Assessment & Adaptation Plan |
|---|---|---|---|
| **Notification Sync** (`XNotifyModule`) | HyperOS 1.0 | Uses `Context.RECEIVER_EXPORTED` (API 33) and D8 Java 17 desugared records. | **Compatible**. Verified via `ReceiveScreenBindingTest`. |
| **Quick Reply Box** (`ReplyHooks`) | HyperOS 1.0 | Hooks SystemUI notification inline reply view. | **Compatible**. |

### 3.4 Root Module Scripts (`module/`)

| Script | Purpose | Android 13 Compatibility |
|---|---|---|
| `customize.sh` | Module installation script | **Gate update needed**: Lower `$API -lt 35` check to `$API -lt 33`. |
| `common.sh` | App installation and LSPosed scope injection | **Compatible**. |
| `boot-completed.sh` | Power key setup, AA role, Google permissions | **Compatible**. |
| `grant-google.sh` | Grants runtime permissions, sets appops, starts calendar sync | **Compatible**. |
| `prepare-audio.sh` | Patches `/odm/etc/resourcemanager.xml` for hotword | **Compatible**. Degrades gracefully if ODM audio file is absent or unsupported. |

---

## 4. Phase 2 Exit Criteria Verification

- [x] Complete codebase audit conducted across all Java, Kotlin, XML, and Shell files.
- [x] Detailed API 33 vs API 34/35 compatibility matrix compiled.
- [x] Hardcoded version gates identified (`library.gradle`, `app/build.gradle`, `module/customize.sh`).
- [x] Graceful degradation paths verified for all optional / modern framework hooks.
- [x] Phase 2 Technical Report documented.

**Status:** Phase 2 complete. Proceeding to Phase 3 (Compatibility Adapters, Capability Detection & Graceful Fallbacks).

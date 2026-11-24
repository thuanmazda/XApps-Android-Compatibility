# COMPATIBILITY ARCHITECTURE: XAPPS ANDROID 13 PORT

**Package Location:** `io.github.leekin2.xapps.common.compat`  
**Subproject:** `:common`  
**Target Platform:** Xiaomi Mi 10S (`thyme`) — Android 13 / API 33 HyperOS 1.0 China  

---

## 1. Architectural Philosophy

Upstream XApps was structured around Android 15 (API 35) assumptions. Porting to Android 13 without sacrificing stability requires moving away from static compile-time SDK gating and replacing it with **Runtime Feature Capability Detection**.

```
┌────────────────────────────────────────────────────────────────────────┐
│                   FeatureCapabilityRegistry                             │
│   • Tracks feature states (ACTIVE, FALLBACK_ACTIVE, UNSUPPORTED, FAILED) │
│   • Categorizes features (A, B, C, D, E)                               │
└──────────────────┬───────────────────────────────┬─────────────────────┘
                   │                               │
┌──────────────────▼──────────────┐ ┌──────────────▼─────────────────────┐
│      AndroidVersionCompat       │ │        XiaomiFrameworkCompat        │
│  • API 33/34/35/36 detection    │ │  • HyperOS 1.0 / MIUI detection    │
│  • Capability queries           │ │  • thyme / Snapdragon 870 checks   │
│  • CredentialManager, Display   │ │  • SingleKeyRule class resolution  │
└──────────────────┬──────────────┘ └──────────────┬─────────────────────┘
                   │                               │
┌──────────────────▼───────────────────────────────▼─────────────────────┐
│                        SystemHookCompat                                 │
│  • Safe step execution with try-catch isolation                         │
│  • Multi-candidate reflection & method resolution                      │
│  • Standardized diagnostic logging and status tracking                 │
└──────────────────────────────────┬─────────────────────────────────────┘
                                   │
┌──────────────────────────────────▼─────────────────────────────────────┐
│                         PackageResolver                                │
│  • Android 13 compliant package visibility queries                     │
│  • Safe validation of Google GMS, Wallet, Search Box                   │
│  • Safe validation of Xiaomi SystemUI, SecurityCenter, Settings       │
└────────────────────────────────────────────────────────────────────────┘
```

---

## 2. Core Compatibility Components

### 2.1 AndroidVersionCompat (`AndroidVersionCompat.java`)
- **Purpose:** Abstract framework differences between API 33 (`TIRAMISU`), API 34 (`UPSIDE_DOWN_CAKE`), API 35 (`VANILLA_ICE_CREAM`), and API 36 (`BAKLAVA`).
- **Capability Queries:**
  - `supportsCredentialManager()`: Returns `false` on API 33, bypassing `com.android.server.credentials.RequestSession` and preventing reflection errors in `system_server`.
  - `supportsScreenRecordingCallback()`: Returns `false` on API 33, safely skipping `WindowManagerService.registerScreenRecordingCallback` (API 35+).
  - `supportsScreenCaptureObserver()`: Returns `false` on API 33, safely skipping `ActivityTaskManagerService.registerScreenCaptureObserver` (API 34+).
  - `supportsDisplayControl()`: Directs `FlagSecureHooks` to use `SurfaceControl.createDisplay` instead of `DisplayControl.createDisplay`.
  - `supportsHardwareFeedbackVibration()`: Enables `VibrationAttributes.USAGE_HARDWARE_FEEDBACK` on API 33+.
  - `supportsAsyncGeocoder()`: Verifies `Geocoder.getFromLocation(..., GeocodeListener)` (API 33+).
  - `supportsSigningDetailsWithDigests()`: Verifies `ApkSignatureVerifier` constructor compatibility on API 33+.

### 2.2 XiaomiFrameworkCompat (`XiaomiFrameworkCompat.java`)
- **Purpose:** Identifies Xiaomi OEM firmware parameters, device identities, and class hierarchy variations.
- **Key Methods:**
  - `isMi10S()`: Checks `Build.DEVICE == "thyme"`, `Build.MODEL == "M2102J2SC"`, and `ro.product.device`.
  - `isHyperOs()` & `isHyperOs1()`: Queries `ro.mi.os.version.name` to detect HyperOS 1.0 (`V816.0.4.0.TGACNXM`).
  - `isChinaRom()`: Checks `ro.miui.region == "CN"` to activate China ROM-specific overrides (Google Play Services region unlock, Find Device Baidu geocoder replacement, Global VoLTE icons).
  - `resolvePowerKeyRuleClass(ClassLoader)`: Multi-candidate reflection resolver searching for single-key policy handlers:
    1. `com.android.server.policy.MiuiSingleKeyRule` (HyperOS 1.0 Android 13)
    2. `com.android.server.policy.singlekeyrule.PowerKeyRule` (HyperOS 1.0 variant)
    3. `com.android.server.input.shortcut.singlekeyrule.PowerKeyRule` (HyperOS 2.0 Android 15)
    4. `com.android.server.policy.MiuiPhoneWindowManager` (Legacy fallback)

### 2.3 SystemHookCompat (`SystemHookCompat.java`)
- **Purpose:** Standardized execution wrapper providing failure isolation, dynamic reflection, and hook status registry.
- **Key Methods:**
  - `executeSafeStep(String hookName, HookStep step)`: Executes a hook inside an isolated try-catch block. If a reflection exception occurs, it logs a standardized diagnostic error, sets the hook state to `FAILED`, and continues executing subsequent hooks.
  - `recordSkipped(String hookName, String reason)`: Records intentional skipping of a hook due to platform SDK constraints (e.g. CredentialManager on API 33).
  - `findFirstMatchingClass(ClassLoader, String... candidates)`: Iterates across candidate class names, returning the first resolvable class.
  - `findMethodSafely(Class, String, Class...)` & `findFieldSafely(Class, String)`: Reflection helpers that bypass private access restrictions and handle inheritance hierarchies.

### 2.4 PackageResolver (`PackageResolver.java`)
- **Purpose:** Android 13 package visibility (`<queries>`) compliant package and component inspector.
- **Key Capabilities:**
  - Resolves package installation and system app status (`ApplicationInfo.FLAG_SYSTEM`) using API 33 `PackageManager.PackageInfoFlags.of(0)`.
  - Verifies component export and availability (`MATCH_SYSTEM_ONLY`).
  - Provides pre-defined constants for all hooked Google and Xiaomi packages.

### 2.5 FeatureCapabilityRegistry (`FeatureCapabilityRegistry.java`)
- **Purpose:** Centralized runtime registry linking every XApps feature to its descriptor, minimum required API level, compatibility classification, and active status.
- **Tracked States:**
  - `ACTIVE`: Feature is running natively or via adaptation on current device.
  - `FALLBACK_ACTIVE`: Feature is active via an alternative implementation (e.g. Circle to Search via QS tile).
  - `UNSUPPORTED_ON_PLATFORM`: Feature is safely disabled by design due to OS limitations (e.g. CredentialManager on Android 13).
  - `DISABLED_BY_USER`: Feature switch turned off by user in XApps preferences.
  - `FAILED`: Feature failed during hook installation and was safely isolated.

---

## 3. Failure Handling & Isolation Guarantee

Under this architecture:
1. **Zero System Crashes:** No hook failure inside `system_server`, `com.android.systemui`, or `com.android.settings` will cause a bootloop or app crash.
2. **Deterministic Fallbacks:** When a platform service is absent (e.g. `ContextualSearchManagerService`), the feature falls back gracefully to a non-intrusive alternative (Quick Settings tile).
3. **Traceable Diagnostics:** Hook statuses are recorded in memory and queryable via LSPosed log output.

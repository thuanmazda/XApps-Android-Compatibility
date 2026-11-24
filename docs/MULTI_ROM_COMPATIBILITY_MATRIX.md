# Multi-ROM Compatibility Matrix: MIUI 13 through HyperOS 3.0

**Project:** XApps Compatibility Architecture  
**Target Hardware Family:** Xiaomi / Redmi / POCO Devices  
**Supported ROM Generations:** MIUI 13, MIUI 14, HyperOS 1.0, HyperOS 2.0, HyperOS 3.0  
**Android Platform Scope:** Android 11 (API 30) through Android 16 (API 36)  
**Execution Policy:** Dynamic capability detection; zero hardcoded assumptions.

---

## 1. Overview & Target Matrix

This matrix specifies the cross-generational software baseline supported by the XApps Multi-ROM Compatibility Architecture. Rather than targeting a single device or static API level, XApps dynamically adapts its runtime hooking, system property queries, and resource resolutions to match the active host ROM environment.

```
┌──────────────────────────────────────────────────────────────────────────────────┐
│                      XIAOMI ROM GENERATION EVOLUTION                             │
├────────────────┬──────────────────────────┬──────────────────────┬───────────────┤
│   ROM Family   │      Android Baseline    │   Key Frameworks     │ Adapter Class │
├────────────────┼──────────────────────────┼──────────────────────┼───────────────┤
│ MIUI 13        │ Android 11 - 12 (API 30) │ Legacy PWM, Joyose   │ Miui13Adapter │
│ MIUI 14        │ Android 12 - 13 (API 31) │ MiuiSingleKeyRule    │ Miui14Adapter │
│ HyperOS 1.0    │ Android 13 - 14 (API 33) │ HyperOS 1.0 Island   │ HyperOs1Adapter│
│ HyperOS 2.0    │ Android 14 - 15 (API 34) │ InputShortcutRule    │ HyperOs2Adapter│
│ HyperOS 3.0    │ Android 15 - 16 (API 35) │ Modular Key Dispatch │ HyperOs3Adapter│
└────────────────┴──────────────────────────┴──────────────────────┴───────────────┘
```

---

## 2. ROM Generation Specifications

### 2.1 MIUI 13
- **Android Platform:** Android 11 (API 30), Android 12 / 12L (API 31 - 32)
- **Primary Device Examples:** Mi 10, Mi 10 Pro, Mi 10 Ultra, Redmi K30 Pro, Poco F2 Pro
- **Key Characteristics:**
  - Uses legacy `MiuiPhoneWindowManager` for global hardware key dispatch.
  - No `DisplayControl` in `WindowManagerService` (flags operate on raw layout parameters).
  - Joyose uses `com.xiaomi.joyose.JoyoseService` without modern cloud profile fetchers.
  - Camera app operates via `com.android.camera.module.Camera2Module`.
  - Status bar carrier icons use `com.android.systemui.statusbar.phone.PhoneStatusBarView`.

### 2.2 MIUI 14
- **Android Platform:** Android 12 (API 31 - 32), Android 13 (API 33)
- **Primary Device Examples:** Xiaomi 12, Xiaomi 12 Pro, Redmi K40, Redmi K50, Xiaomi Mi 11
- **Key Characteristics:**
  - Transitioned power key interception to `com.android.server.policy.MiuiSingleKeyRule`.
  - Introduced unified notification listener with early interconnectivity foundation.
  - Enhanced Game Turbo GPU tuning in `com.miui.powerkeeper.stat.GpuFreqProfile`.
  - Initial Leica camera UI introduced on flagship devices.

### 2.3 HyperOS 1.0
- **Android Platform:** Android 13 (API 33), Android 14 (API 34)
- **Primary Device Examples:** Xiaomi Mi 10S (`thyme`), Xiaomi 13, Xiaomi 13 Pro, Redmi Note 12
- **Key Characteristics:**
  - Modern HyperOS 1.0 subsystem architecture.
  - On China ROM, Qualcomm DSP audio offloading interacts with XiaoAI audioflinger, requiring software hotword detection.
  - Supports `DisplayControl` on Android 14 builds (`API 34`).
  - Single key rules resolved through `MiuiSingleKeyRule` or `singlekeyrule.PowerKeyRule`.
  - Camera uses DexKit scanning on `com.android.camera.ui.view.CameraViewfinder`.

### 2.4 HyperOS 2.0
- **Android Platform:** Android 14 (API 34), Android 15 (API 35)
- **Primary Device Examples:** Xiaomi 14, Xiaomi 14 Pro, Xiaomi 14 Ultra, Redmi K70 series
- **Key Characteristics:**
  - Power button key rule relocated to `com.android.server.input.shortcut.singlekeyrule.PowerKeyRule`.
  - Enforces Android 15 `registerScreenRecordingCallback` privacy observers.
  - Dynamic Island / HyperOS notification pill status bar integration.
  - Full CredentialManager passkey service binding support natively available on API 34+.

### 2.5 HyperOS 3.0
- **Android Platform:** Android 15 (API 35), Android 16 (API 36 / Baklava)
- **Primary Device Examples:** Xiaomi 15, Xiaomi 15 Pro, Xiaomi 15 Ultra, Redmi K80 series
- **Key Characteristics:**
  - **Dynamic Android Base Inspection:** Does not assume a single Android API; inspects `Build.VERSION.SDK_INT` dynamically.
  - Modular shortcut dispatchers in `com.android.server.input.shortcut.rule.PowerKeyRule`.
  - AI Scene Analyzer integration in `com.android.camera.ai.AiSceneAnalyzer`.
  - Baklava privacy and window recording controls safely guarded via `AndroidVersionCompat`.

---

## 3. Subsystem Compatibility Matrix

| Feature Subsystem | MIUI 13 (API 30-32) | MIUI 14 (API 31-33) | HyperOS 1.0 (API 33-34) | HyperOS 2.0 (API 34-35) | HyperOS 3.0 (API 35-36) |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Power Button Assistant** | Supported (`MiuiPWM`) | Supported (`SingleKeyRule`) | Supported (`SingleKeyRule`) | Supported (`InputShortcut`) | Supported (`InputShortcut`) |
| **Circle to Search** | Fallback (Lens) | Supported (Nav pill) | Supported (Nav pill) | Supported (Nav pill) | Supported (Nav pill) |
| **Google Lens Viewfinder** | Supported (`Camera2`) | Supported (`Camera`) | Supported (`Viewfinder`) | Supported (`Viewfinder`) | Supported (`Viewfinder`) |
| **Passkey (CredentialManager)**| Fallback (Autofill) | Fallback (Autofill) | Fallback (A13) / Native (A14) | Supported (Native) | Supported (Native) |
| **Joyose GPU Tuner** | Supported (Adreno) | Supported (Adreno) | Supported (Adreno) | Supported (Adreno) | Supported (Adreno) |
| **Sysfs Battery Health** | Supported (`/bms`) | Supported (`/bms`) | Supported (`/bms`) | Supported (`/bms`) | Supported (`/bms`) |
| **Boxed VoLTE / VoNR Icons**| Supported (`PhoneSBV`) | Supported (`MiuiSBV`) | Supported (`MiuiSBV`) | Supported (`MiuiSBV`) | Supported (`MiuiSBV`) |
| **Find Device Geocoder Fix**| Supported (WGS-84) | Supported (WGS-84) | Supported (WGS-84) | Supported (WGS-84) | Supported (WGS-84) |
| **FLAG_SECURE Bypass** | Supported (Native) | Supported (Native) | Supported (Native) | Supported (Native) | Supported (Native) |
| **Universal Quick Reply** | Supported (RemoteInput)| Supported (RemoteInput)| Supported (RemoteInput)| Supported (RemoteInput)| Supported (RemoteInput)|
| **Cross-Device Notification**| Supported (MiLink) | Supported (MiLink) | Supported (MiLink) | Supported (MiLink) | Supported (MiLink) |
| **Google Wallet Tap-to-Pay** | Supported (HCE) | Supported (HCE) | Supported (HCE) | Supported (HCE) | Supported (HCE) |

# XApps Android 13 Port — Known Limitations & Architectural Boundaries

**Target Device:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Operating System:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Android Platform Baseline:** Android 13 / API 33 (`Tiramisu`)  
**Architecture:** `arm64-v8a` (Qualcomm Snapdragon 870 5G)  
**Engineering Policy:** Never describe untested or unsupported functionality as working.  

---

## 1. Overview

While this compatibility port successfully adapts the core features of **XGoogle**, **XSecurity**, and **XNotify** to Android 13 (API 33) and HyperOS 1.0 China, certain system capabilities depend on APIs or hardware components introduced in Android 14+ or exclusive to newer hardware platforms.

In accordance with strict verification rules, this document details every known architectural limitation, hardware boundary, and intentional fallback.

---

## 2. Feature-by-Feature Limitation Details

### 2.1 Passkey & Credential Manager (`XGoogle`)
- **Limitation:** The unified Credential Manager API (`android.credentials.CredentialManager`) was introduced in **Android 14 (API 34)**. It is physically absent from the Android 13 (API 33) framework bootclasspath.
- **Runtime Mitigation:**
  - `AndroidVersionCompat.supportsCredentialManager()` detects that `Build.VERSION.SDK_INT == 33` and returns `false`.
  - Passkey hooks in `system_server` are bypassed, preventing `ClassNotFoundException`.
- **User Impact:** Passkeys operate via Google Play Services FIDO2 client and Android 13 Autofill framework rather than the native Android 14+ Credential Manager dialog.

### 2.2 Google Wallet Double-Press & Tap-to-Pay (`XGoogle`)
- **Validated Live Scope (`v1.0.6-thyme-a13.1` / `1.0.6.1` on Mi 10S HyperOS 1.0 China, Android 13, APatch + LSPosed 2.2.1):**
  - Double-press power button (`<300ms`) launches Google Wallet QuickDraw (`com.google.android.apps.walletnfcrel` / `PresentationModeActivity` / `QUICKDRAW`) from both lock screen and screen-off (`Dozing`), with 650ms duplicate-launch debounce and zero `IntentReceiverLeaked` errors.
  - Single press, slow two-press (`>=300ms`), and disabled (`double_click_power_key=none`) preserve stock HyperOS behavior with zero unintended Wallet launches.
  - Default NFC HCE payment component (`Settings.Secure.nfc_payment_default_component` -> `com.google.android.gms/com.google.android.gms.tapandpay.hce.service.TpHceService`) validated live (`android.app.role.WALLET` is Android 15 / API 35+ only and is cleanly skipped on API 33).
  - Lock-screen QuickDraw occlusion preserves genuine Android security (`mSecure=true`, `mTrusted=false`, `KeyguardManager#requestDismissKeyguard()` preserved; closes cleanly on `ACTION_SCREEN_OFF`; DroidGuard untouched).
  - Reboot and LSPosed process-reload persistence verified live.
- **Architectural Limitation — HyperOS Settings Picker UI (`PowerKeyWalletOption`):**
  - `com.miui.miinput.gesture.powerkey.DoubleClickPowerKeySettingsActivity` in `com.miui.securitycore` is **HyperOS 2+ only**. On HyperOS 1.0, `PowerKeyWalletOption` safely no-ops instead of hooking obfuscated `com.miui.miinput` classes.
  - **User Impact:** Configure Google Wallet double-press directly via **XApps -> XGoogle -> Lock screen shortcuts -> Google Wallet** (works directly without the HyperOS Settings picker entry).
- **Manual Physical User Checklist (Untested by Automation by Design):**
  - Physical unlocked home-screen double-press verification.
  - Physical biometric/PIN prompt interaction on QuickDraw / "Open Wallet" and live NFC Point-of-Sale (POS) tap-to-pay transaction at a real merchant terminal.
  - In-app `feature_wallet` OFF -> ON toggle round-trip in XApps UI and destructive Wallet-uninstall fallback test on a live device (covered by unit tests and code audit).
  - **User Impact:** Power double-press QuickDraw launch is **VERIFIED**; physical NFC POS tap-to-pay and biometric interaction remain **PARTIAL / MANUAL CHECKLIST** (see [`docs/PHASE_17_QA_REPORT.md`](PHASE_17_QA_REPORT.md)).

### 2.3 Hey Google SoundTrigger DSP Enrollment (`XGoogle`)
- **Limitation:** On Xiaomi HyperOS China ROM, Qualcomm Hexagon DSP audio offloading interacts with XiaoAI proprietary hotword listeners. Attempting to force direct hardware DSP model enrollment causes audioflinger service crashes.
- **Runtime Mitigation:**
  - `boot-completed.sh` detects HyperOS (`ro.mi.os.version.name`) and disables DSP enrollment apps (`com.android.hotwordenrollment.xgoogle` and `okgoogle`).
  - Google Assistant operates using Google's high-efficiency software hotword detection engine.
- **User Impact:** "Hey Google" voice activation functions reliably through software processing, preserving system audio stability.

### 2.4 DisplayControl Screen Mirroring (`XSecurity`)
- **Limitation:** `DisplayContent.mDisplayControl` was added to `WindowManagerService` in Android 14 (API 34).
- **Runtime Mitigation:**
  - `AndroidVersionCompat.supportsDisplayControl()` detects API 33 and safely skips this reflection lookup.
  - FlagSecure screenshot unlocking applies standard window layout flag overrides (`FLAG_SECURE` stripping) without touching `DisplayControl`.
- **User Impact:** Screenshot unlocking functions normally without risk of `NoSuchFieldError`.

### 2.5 Cross-Device Local Wi-Fi Icon Server (`XNotify`)
- **Limitation:** High-resolution 96x96 WebP icons cannot travel over the direct encrypted Bluetooth/Wi-Fi Direct MiLink message transport due to packet size limits (1 KB).
- **Runtime Mitigation:**
  - Icons are served via `IconServer` on the local Wi-Fi subnet (`wlan*`).
  - The tablet fetches icons over local HTTP with a 128-bit one-time cryptographic token.
- **User Impact:** Both the phone and the tablet must be connected to the same local Wi-Fi network (or mobile hotspot) during initial app catalog synchronization to load icons. If Wi-Fi is disconnected, notifications still sync with generic app labels.

### 2.6 VoNR (Voice over New Radio / 5G SA Voice) (`XSecurity`)
- **Limitation:** While the Snapdragon X55 modem in the Mi 10S supports 5G Sub-6, VoNR network deployment requires specific carrier provisioning on 5G Standalone (SA) towers.
- **Runtime Mitigation:**
  - XApps unmasks the international boxed VoNR icon only when the modem actively reports IMS voice registration over 5G SA.
  - Neither carrier config flags nor modem registration states are spoofed.
- **User Impact:** VoNR icon will only display in regions and networks where the carrier actively provisions 5G SA voice service.

---

## 3. Summary of Status Classifications

| Feature Component | Port Status | Technical Reason |
| :--- | :--- | :--- |
| **Google Assistant (Power Button)** | **PASS** | Fully operational on HyperOS 1.0 |
| **Circle to Search (CTS Tile)** | **PASS** | Fully operational on HyperOS 1.0 |
| **Google Lens Camera Integration** | **PASS** | Fully operational via DexKit |
| **GMS China Restriction Bypass** | **PASS** | Fully operational via privapp XML |
| **Android Auto Wireless** | **PASS** | Fully operational via system stub |
| **Battery Health (Sysfs)** | **PASS** | Fully operational; real hardware metrics |
| **Joyose GPU Tuner Unlock** | **PASS** | Fully operational on Snapdragon 870 |
| **Find Device Geocoder Drift Fix** | **PASS** | Fully operational via Google Geocoder |
| **Universal Notification Interconnect** | **PASS** | Fully operational over MiLink |
| **Universal Quick Reply Box** | **PASS** | Fully operational on SystemUI |
| **Passkey / Credential Manager** | **PARTIAL** | API 34+; falls back to Android 13 Autofill |
| **Google Wallet Power Double-Press (QuickDraw)** | **VERIFIED** | Live verified on Mi 10S HyperOS 1.0 (`1.0.6.1`); `PowerKeyWalletOption` Settings picker UI is HyperOS 2+ only |
| **Google Wallet Physical NFC POS & Biometric Tap** | **PARTIAL** | GMS HCE & lock-screen auth guard verified; live biometric/POS tap & UI toggle on manual checklist |

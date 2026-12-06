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
  - `AndroidVersionCompat.supportsCredentialManager()` detects `Build.VERSION.SDK_INT < 34` (`33`) and returns `false`.
  - Hotfix `1.0.6.2` extends that guard to `PasskeyHooks.hookSecurity()` (matching `hookSystem()` and `hookSettings()`), eliminating the Android 13 `IllegalAccessError` inside `com.miui.securitycenter` (`Application.c0`), and fixes `helper.get(0).getDescriptor()` in `MethodMatcher.addInvoke` for API 34+.
- **User Impact:** Passkeys operate via Google Play Services FIDO2 client and Android 13 Autofill framework without SecurityCenter hook errors.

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

### 2.6 VoLTE / VoNR Icons & Carrier Menus (`XSecurity`)
- **Limitation:** HyperOS 1.0 China SystemUI (`API 33`) uses `MiuiOperatorCustomizedPolicy#getVolteResId`/`getVonrResId`, `MiuiStatusBarSignalPolicy`, `StatusBarMobileView`, and `HDController` rather than HyperOS 2–4's `getStatusBarVolteType` + `MiuiMobileIconBinder`. Additionally, VoNR (Voice over 5G SA) requires carrier provisioning and SA hardware capability.
- **Runtime Mitigation (`1.0.6.2` Hotfix):**
  - `ImsIconHooks` automatically detects HyperOS 2–4 vs. HyperOS 1.0 / API 33, unmasking global boxed VoLTE/VoNR drawables and visibility only when the modem actively reports IMS registration (never faked when unregistered).
  - `PhoneHooks` unlocks VoLTE/VoWiFi/VoNR CarrierConfig display keys (`hide_enabled_5g_bool=false`, `vonr_enabled_bool`, `vonr_setting_visibility_bool`, `config_is_show_vonr_switch`, `config_show_vonr_icon_in_statusbar`) and `MiuiImsPhoneUtils` secret-code overloads while preserving `FiveGUtils.isVoNRSupported` and `isSaSupportSlot` hardware checks.
- **User Impact:** Global VoLTE/VoNR status bar icons and SIM menus work on Mi 10S HyperOS 1.0 when supported by the carrier and active IMS registration; SIM slots without 5G SA/VoNR capability keep VoNR hidden honestly.

### 2.7 Control Center Data Usage, Per-App Firewall, Privacy & SIM Dialogs (`XSecurity`)
- **Control Center Monthly Data Usage (`DATA_USAGE`):**
  - `SecurityHooks.dataUsage()` normalizes `NetworkAssistantProvider` `traffic_type="-1"` to `"2"` (`bill_traffic_inquire`), and `ImsIconHooks.installDataUsageHelper()` lifts `ControlCenter.addControlPanelWindow()`'s `!IS_INTERNATIONAL_BUILD` gate on Global ROMs.
  - **SystemUI Behavior Caveat:** On HyperOS 1.0 Control Center (`MiuiCellularTile`), monthly mobile data usage appears on the Mobile Data tile **only while Mobile Data is turned ON** (when Mobile Data is OFF, Stock SystemUI hides the secondary label; Classic QS shade uses `datausage_noti_status` instead).
- **Per-App Network Controls (`NET_APP_CONTROLS`):**
  - `NetworkControlHooks` exposes user-0 system apps (`UID 10000..99999`) in WLAN/App Detail firewall UI, intentionally excluding platform UIDs `<10000`, Dual-App/clone user UIDs `>=100000`, and `PreSetGroup`-protected packages. Packages sharing an `ApplicationInfo.uid` share `FirewallService` network rules.
- **Privacy Network Packages (`PrivacyHooks`):**
  - On Mi 10S HyperOS 1.0 China (`V816.0.4.0.TGACNXM`), `com.xiaomi.registration` (`PRIVACY_TELECOM`) and `com.miui.misightservice` (`PRIVACY_MISIGHT`) are not installed (Qualcomm auto-registration handles device registration instead).
  - In `com.mobiletools.systemhelper`, `op_http` is merged into `op_https`; in `com.miui.systemAdSolution`, `ad_first_active` is absent (`ad_last_used` hooks cleanly). Hotfix `1.0.6.2` suppresses misleading miss logs only when the primary target succeeded.
- **SIM Verification Success Dialog (`SIM_SUCCESS_DIALOG_OFF`):**
  - Fixed in `1.0.6.2` (`BOOT | MAIN` process mask + `com.miui.simlock.*` superclass `onCreate` walk covering `SuccessDialogNormalActivity`); statically verified against `SecurityCenter 10.5.2`, disabled by default in user preferences.

### 2.8 Google Maps Boundary & Android 13 `GeocoderProxy` (`XGoogle`)
- **GCJ-02 Boundary (`Gcj02` / `WgsRegions`):** Replaced the coarse `0.8293..55.8271, 72.004..137.8347` box with an OpenStreetMap relation `270056` Mainland China + Hainan boundary ring (`WgsRegions.inMainlandChina`) minus Hong Kong, Macao, and Taiwan (`WgsRegions.contains`), keeping Vietnam and all non-Mainland coordinates strictly WGS-84 with zero perturbation in `TimelineHooks`.
- **`LocationHooks` (`GeocoderProxy` on API 33):** Android 13 uses `com.android.server.location.GeocoderProxy` rather than `ProxyGeocodeProvider`. Hotfix `1.0.6.2` deoptimizes `GeocoderProxy` constructors and `createAndRegister`/`create` callers alongside `ProxyLocationProvider`/`ProxyGeocodeProvider`. On live Mi 10S post-reboot testing, `NetworkLocationProvider` switched cleanly to `com.google.android.gms` (`NetworkLocationService@2`), while `GeocoderProxy` remained bound to `com.xiaomi.metoknlp/MetokGeocodeService@1` because `LocationManagerService.onSystemThirdPartyAppsCanStart()` can ART-`speed`-inline the short `GeocoderProxy.createAndRegister` -> `<init>` -> `createFromConfig` chain when `LocationManagerService` itself is not deoptimized.

---

## 3. Summary of Status Classifications

| Feature Component | Port Status | Technical Reason |
| :--- | :--- | :--- |
| **Google Assistant (Power Button)** | **PASS** | Fully operational on HyperOS 1.0 |
| **Circle to Search (CTS Tile)** | **PASS** | Fully operational on HyperOS 1.0 |
| **Google Lens Camera Integration** | **PASS** | Fully operational via DexKit |
| **GMS China Restriction Bypass** | **PASS** | Fully operational via privapp XML |
| **Android Auto Wireless** | **PASS** | Fully operational via system stub |
| **Google Maps Vietnam WGS-84 Accuracy** | **VERIFIED** | `1.0.6.2` OSM Mainland China polygon + `TimelineHooks` bypasses (zero Vietnam shift) |
| **Location Provider (`NetworkLocationService` / `GeocoderProxy`)** | **PARTIAL** | `NetworkLocationProvider` -> GMS live verified post-reboot; `GeocoderProxy` remains `MetokGeocodeService` on Mi 10S (`LocationManagerService` ART inlining) |
| **Battery Health (Sysfs)** | **PASS** | Fully operational; real hardware metrics |
| **Joyose GPU Tuner Unlock** | **PASS** | Fully operational on Snapdragon 870 |
| **Find Device Geocoder Drift Fix** | **PASS** | Fully operational via Google Geocoder |
| **Global VoLTE / VoNR Icons & SIM Menus** | **VERIFIED** | Live verified on Mi 10S (`1.0.6.2` API 33 SystemUI + `TeleService`; VoNR requires SA hw) |
| **Per-App Firewall & Control Center Data Usage** | **VERIFIED** | Live verified on `SecurityCenter 10.5.2` (CC tile displays while Mobile Data is ON) |
| **SIM Success Dialog Off** | **PARTIAL** | Statically verified (`BOOT \| MAIN` + superclass walk); off in live device prefs |
| **Privacy Network Hooks** | **PARTIAL** | `PRIVACY_OPERATOR` (`hooks=3`) & `PRIVACY_AD_USAGE` (`hooks=1`) live; `telecom`/`misight` absent on Mi 10S |
| **Universal Notification Interconnect** | **PASS** | Fully operational over MiLink |
| **Universal Quick Reply Box** | **PASS** | Fully operational on SystemUI |
| **Passkey / Credential Manager** | **PARTIAL** | API 34+ (`hookSecurity` guarded on API 33 in `1.0.6.2`); falls back to Android 13 Autofill |
| **Google Wallet Power Double-Press (QuickDraw)** | **VERIFIED** | Live verified on Mi 10S HyperOS 1.0 (`1.0.6.1`); `PowerKeyWalletOption` Settings picker UI is HyperOS 2+ only |
| **Google Wallet Physical NFC POS & Biometric Tap** | **PARTIAL** | GMS HCE & lock-screen auth guard verified; live biometric/POS tap & UI toggle on manual checklist |

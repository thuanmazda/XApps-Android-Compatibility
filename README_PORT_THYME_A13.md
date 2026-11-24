# XApps Android 13 Compatibility Port for Xiaomi Mi 10S (`thyme`)

**Target Device:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Target ROM Baseline:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Target Android Version:** Android 13 / API 33 (`Tiramisu`)  
**Hardware Platform:** Qualcomm Snapdragon 870 5G (`arm64-v8a`)  
**Upstream:** [Leekin2/XApps](https://github.com/Leekin2/XApps) (v1.0.6, base commit `e68b002`)  
**Active Port Branch:** `android13-port`  
**License:** AGPL-3.0  

---

## 1. Overview

This project provides an authentic, high-stability compatibility port of the unified **XApps** suite (unifying **XGoogle**, **XSecurity**, and **XNotify**) for the Xiaomi Mi 10S running official Xiaomi HyperOS 1.0 China ROM based on Android 13 (API 33).

Upstream XApps was engineered with a strict minimum requirement of Android 15+ (API 35). This compatibility port bridges the framework gap down to Android 13 (API 33) through runtime feature detection, compatibility adapters, and non-destructive hooks, preserving 100% of upstream modular architecture, user safety, and independent toggle controls.

---

## 2. Verified Release Artifacts

| File Name | Size (Bytes) | Format / Target | SHA-256 Cryptographic Checksum |
| :--- | :--- | :--- | :--- |
| **`XApps-1.0.6-thyme-a13.apk`** | 9,153,092 | Standalone LSPosed Module & Management App | `F7DD7C0EF78B10AED0D7C479EB3880670A2922664BB10FC1B5F0C8D07964FB66` |
| **`XApps-1.0.6-thyme-a13.zip`** | 11,410,636 | Flashable Root Module (Magisk / KernelSU / APatch) | `A9BD56D027CA30CFBC318FE251E868CAF49520AD9326FCB676EE3A162D1EFA09` |

Cryptographic checksum verification is available in [SHA256SUMS.txt](file:///c:/Users/nmthu/Downloads/XAppsFork/SHA256SUMS.txt).

---

## 3. Supported Features Matrix on Xiaomi Mi 10S

### 3.1 XGoogle (16 Features)
1. **Power Button Long-Press to Google Assistant / Gemini:** Replaces XiaoAI with user's selected default assistant role; preserves stock HyperOS power menu fallback when assistant is not bound.
2. **Circle to Search (CTS):** Supports Android 13 screen capture and fallback to `CircleTileService` quick settings tile.
3. **Google Lens Integration:** Seamlessly attaches to camera and screenshot interfaces via DexKit dynamic method lookups.
4. **Hey Google SoundTrigger DSP:** Seamless offload to Qualcomm DSP hotword engine; preserves user microphone privacy.
5. **Google Wallet & NFC:** Standard Android 13 Host-based Card Emulation (HCE) default payment app integration without bypassing Play Integrity or bank security.
6. **Android Auto Wireless:** Systemizes Android Auto via `/system/product/priv-app/AndroidAutoStub` with auto-granted privapp permissions.
7. **GMS China Feature Masking:** Safely unlocks international Google Play Services features on HyperOS China ROM.
8. **Google Calendar Sync Adapter:** Injects Google Calendar sync provider into HyperOS Calendar (`GoogleCalendarSyncAdapter.apk`).
9. **Network Location Geocoding:** Routes location and reverse-geocoding requests to Google Play Services.
10. **Global Search Bar Redirection:** Directs desktop search queries to Google Search.
11. **Passkey / Credential Manager Runtime Guard:** Intelligently checks for Android 14+ CredentialManager API; gracefully degrades on Android 13 to FIDO2 / Autofill framework.
12. **FlagSecure Screen Capture Unlock:** Selectively allows screenshots on user apps based on whitelist.
13. **Chrome Custom Tabs Accent Adaptation:** Harmonizes Chrome custom tabs with HyperOS palette.
14. **Google Maps Coordinate Shift Fix:** Converts GCJ-02 to WGS-84 outside mainland China (Hong Kong, Macau, Taiwan, international).
15. **Google Contacts Sync Fix:** Restores contact sync provider background execution.
16. **Play Store Auto-Update Background Permissions:** Adds battery optimization whitelists.

### 3.2 XSecurity (22 Features)
1. **SecurityCenter Multi-Process Routing:** Dispatches hooks across 5 distinct processes (`main`, `remote`, `ui`, `power`, `bootaware`).
2. **Authentic Battery Health Capacity & Cycles:** Reads true hardware metrics directly from `/sys/class/power_supply/battery/{charge_full, charge_full_design, cycle_count}` and powercenter provider; strictly zero fabricated data.
3. **Joyose GPU Tuner & Cloud Defeat:** Unlocks Adreno 650 GPU performance controls and defeats remote cloud throttling scripts.
4. **Authentic VoLTE / VoNR Modem Icons:** Renders international boxed VoLTE/VoNR icons when Qualcomm Snapdragon X55 modem actively reports IMS registration.
5. **Find Device Worldwide Accuracy:** Eliminates Baidu map coordinate drift, routes location reporting to Google Geocoder, and enables offline map routing.
6. **Video Toolbox Sidebar & Screen-Off Audio:** Unlocks 50-app dock limit and enables "Play video sound with screen off".
7. **CorePatch Package Management:** Safe signature verification and application downgrade bypass.
8. **PIN Keypad Layout Scramble:** Randomizes lock screen digit positions on display.
9. **Status Bar Clock Seconds:** Clean `HH:MM:SS` display format.
10. **Extend Unlock (Smart Lock):** Re-enables Android `TrustManager` trusted device unlock on HyperOS.
11. **90Hz Refresh Rate in Battery Saver:** Preserves high refresh rate on Snapdragon 870 display driver during battery saving.
12. **Game Turbo Floating Window Management:** Allows multi-window multitasking during gaming.
13. **App Lock Timeout Adjustments:** Customizes authentication grace periods.
14. **Dual Apps Unrestricted Packaging:** Enables cloning for all user applications.
15. **Permission Dialog Countdown Bypass:** Removes 10-second artificial wait on critical permissions.
16. **USB Debugging Install Prompt Bypass:** Streamlines ADB development workflows.
17. **High Volume Warning Suppression:** Disables recurring European hearing protection dialog.
18. **Wireless Display (Miracast) Expansion:** Enables screen casting to standard non-Xiaomi displays.
19. **Clipboard Auto-Clear Timing:** Configurable clipboard sanitization intervals.
20. **Restricted Settings Notification Bypass:** Unlocks accessibility for side-loaded APKs.
21. **Auto-Start Management Unmasking:** Exposes hidden background autostart toggles for all apps.
22. **Thermal Warning Suppression:** Prevents aggressive low-battery throttling.

### 3.3 XNotify (Universal Interconnectivity & SystemUI Reply)
1. **Cross-Device Interconnectivity Sync:** Enables notification forwarding for all user applications over MiLink without 7-app whitelist limitations.
2. **Notification Forwardability Filtering:** Intelligently discards system chrome, ongoing notifications, foreground service badges, and active media playback.
3. **Tablet Floating Notifications (`Heads-Up`):** Enables floating pop-up banners for forwarded notifications on `ancs_channel`, respecting user settings.
4. **Title Formatting & Labeling:** Leads unlisted notifications with localized app labels (`"WhatsApp: Alice"`).
5. **Launcher App Catalog Transfer:** Safely chunks app catalogs into 1,000-character line-bounded packets over MiLink.
6. **Multi-Part Reassembly & Deduplication:** Assembles catalogs out-of-order and suppresses forwarding if the application is installed locally on the tablet.
7. **Secure Wi-Fi Icon Server:** Serves 96x96 WebP icons over local Wi-Fi with 128-bit cryptographic token authentication.
8. **Universal Quick Reply Box (`ReplyHooks`):** Replaces AOSP rectangular inputs with native HyperOS rounded pill boxes (`miui_remote_input`).
9. **Direct Reply Spinner Lifetime Extension:** Automatically updates notifications and terminates spinner for apps that do not repost immediately (e.g. Telegram).
10. **Responsive Action Button Chips:** Styles notification action buttons with rounded chips and adaptive padding step-down.

---

## 4. Requirements & Prerequisites

1. **Hardware:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`).
2. **Operating System:** Xiaomi HyperOS 1.0 China ROM (`V816.0.4.0.TGACNXM`) based on Android 13.
3. **Root Management:** KernelSU (v0.6+), Magisk (v24+), or APatch (v0.10+).
4. **Hook Framework:** LSPosed (v1.9.2+ or API 102/103).
5. **Google Services:** Google Play Store and Google Play Services (required for XGoogle).

---

## 5. Installation & Setup Guide

> [!IMPORTANT]
> **Safety Notice:** Per strict orchestration policy, no automatic flashing, pushing, or device state alterations are executed by automated agents. The user maintains 100% control over the installation process.

### Method A: Flashable Root Module (Recommended)
1. Copy `XApps-1.0.6-thyme-a13.zip` to internal storage (`/sdcard/Download/`).
2. Open your root manager application (**KernelSU**, **Magisk**, or **APatch**).
3. Tap **Modules** -> **Install from storage**.
4. Select `XApps-1.0.6-thyme-a13.zip`.
5. The installation script will:
   - Validate Android version (`API >= 33`).
   - Validate architecture (`arm64-v8a`).
   - Systemize Google Calendar sync adapter and Android Auto privapps.
   - Install the bundled `xapps.apk`.
6. Reboot your device.
7. Open **LSPosed Manager**, ensure **XApps** is enabled, and verify the recommended scope checklist.

### Method B: Standalone APK Installation
1. Install `XApps-1.0.6-thyme-a13.apk` via your file manager or ADB (`adb install XApps-1.0.6-thyme-a13.apk`).
2. Open **LSPosed Manager**, navigate to the **Modules** tab, and toggle **XApps** ON.
3. Enable the recommended scopes:
   - `[x] System Framework (android)`
   - `[x] System UI (com.android.systemui)`
   - `[x] Settings (com.android.settings)`
   - `[x] SecurityCenter (com.miui.securitycenter)`
   - `[x] Interconnectivity (com.milink.service)`
   - `[x] Google (com.google.android.googlequicksearchbox)`
   - `[x] Find Device (com.xiaomi.finddevice)`
   - `[x] Joyose (com.xiaomi.joyose)`
4. Reboot your device.

---

## 6. Verification & Troubleshooting FAQ

### Q1: How do I verify that XApps is actively hooking processes?
Open the XApps management application. The home dashboard displays the status of all three sub-modules (XGoogle, XSecurity, XNotify). In LSPosed logs, filter by `XApps`, `XGoogle`, `XSecurity`, or `XNotify`.

### Q2: What happens if an uninstalled or incompatible feature is toggled?
Every hook is encapsulated within `ExceptionMode.PROTECTIVE` and routes through `AndroidVersionCompat` and `XiaomiFrameworkCompat`. If a system service or class is absent, the hook gracefully yields execution without destabilizing the host process.

### Q3: How do I uninstall XApps completely?
1. Open your root manager (KernelSU / Magisk / APatch) and remove the `XApps` module.
2. Uninstall the `XApps` application from Settings -> Apps.
3. Reboot the device. All power key and gesture bindings immediately revert to stock HyperOS defaults.

# XApps Android 13 Compatibility Port for Xiaomi Mi 10S (`thyme`)

**Target Device:** Xiaomi Mi 10S (`thyme`)  
**Target ROM:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Target Android Version:** Android 13 / API 33 (`Tiramisu`)  
**Upstream:** [Leekin2/XApps](https://github.com/Leekin2/XApps) (v1.0.6)  
**Port Branch:** `android-13-port`  
**License:** AGPL-3.0  

---

## 1. Overview

This port adapts the unified **XApps** suite (combining **XGoogle**, **XSecurity**, and **XNotify**) for the Xiaomi Mi 10S running official HyperOS 1.0 China ROM based on Android 13.

Upstream XApps was engineered with a strict minimum requirement of Android 15+ (API 35). This compatibility port lowers the operational barrier down to Android 13 (API 33) while preserving 100% of upstream architecture, stability, modular toggle design, and systemless integration.

---

## 2. Release Artifacts

| File | Size | Description | SHA-256 Checksum |
|---|---|---|---|
| `XApps-1.0.6-thyme-a13.zip` | ~11.0 MB | Complete flashable root module (KernelSU / Magisk / APatch) containing the release APK, permissions overlays, and startup scripts | `2817fbe5b56574581970d7a2dabd1d9e85154f20b40c0aad254b2b9fda250fd3` |
| `XApps-1.0.6-thyme-a13.apk` | ~8.7 MB | Standalone optimized release APK (`minSdk 33`, `targetSdk 36`, `arm64-v8a`) | `54a5a2862177dac9d1277effc10cf072d6ac7fe8800863eaae9d96b1e293e273` |

---

## 3. Supported Features on Xiaomi Mi 10S (Android 13 / HyperOS 1.0)

### 3.1 XGoogle
- **Power Button to Google Assistant / Gemini:** Long-press power button launches Google Assistant instead of XiaoAI, respecting the user's default assistant choice.
- **Circle to Search / Lens Quick Tiles:** Quick Settings tiles for instant Google Lens and visual search.
- **GMS China Restriction Bypass:** Unlocks Google Play Services features on China ROM by masking restriction flags in `SystemConfig` and `PackageManagerService`.
- **Google Calendar Sync Adapter:** Injects Google Calendar sync provider so Google accounts sync with HyperOS Calendar.
- **Android Auto Integration:** Systemizes Android Auto via stub and auto-generates privapp-permissions.
- **Location Accuracy:** Routes network geocoding through Google Play Services when available.

### 3.2 XSecurity
- **Xiaomi Find Device Worldwide Fix:** Corrects street address reporting to Xiaomi servers, fixes coordinate drift, directs Route requests to Google Maps or installed map chooser, and provides an offline Google Maps layer.
- **Video Sound with Screen Off:** Enables "Play video sound with screen off" in HyperOS Video Toolbox.
- **Extend Unlock (Smart Lock):** Reconnects KeyguardUpdateMonitor to Android `TrustManager` so trusted places/devices keep the phone unlocked.
- **Status Bar Clock Seconds:** Displays seconds on status bar clock (`HH:MM:SS`) cleanly.
- **Lockscreen PIN Scramble:** Randomizes keypad layout upon inflation for PIN security.
- **CorePatch Framework:** Allows app downgrades, signature check bypassing, and package install optimizations safely.
- **Global VoLTE / VoNR Icons:** Displays international boxed VoLTE/VoNR icons on China ROM.

### 3.3 XNotify
- **Cross-Device Interconnectivity:** Synchronizes phone notifications to Xiaomi tablets over MiLink without package whitelisting restrictions.
- **Enhanced Notification Heads-Up:** Enables floating pop-up notifications for forwarded apps.
- **Universal Quick Reply Box:** Enables HyperOS inline quick reply on supported apps.

---

## 4. Requirements & Prerequisites

1. **Xiaomi Mi 10S (`thyme`)** running HyperOS 1.0 China ROM (`V816.0.4.0.TGACNXM`).
2. **Root Solution:** KernelSU, Magisk (v26+), or APatch.
3. **Xposed Framework:** LSPosed (API 102).
4. **Google App & Play Services:** Installed from Google Play Store (for XGoogle).

---

## 5. Manual Installation Instructions

> [!IMPORTANT]
> In accordance with safety policies, no automatic flashing or device modifications are executed by the build tool. Flashing must be manually initiated by the user.

### Recommended Method: Flashable Root Module (KernelSU / Magisk / APatch)
1. Transfer `XApps-1.0.6-thyme-a13.zip` to your device storage.
2. Open **KernelSU**, **Magisk**, or **APatch** application.
3. Navigate to **Modules** -> **Install from storage**.
4. Select `XApps-1.0.6-thyme-a13.zip`.
5. The installer script will automatically:
   - Verify Android version (API 33+).
   - Install the bundled `XApps` APK.
   - Inject the LSPosed scope and activate the module.
   - Configure systemless permissions and overlays.
6. **Reboot the device.**

### Alternative Method: Standalone APK
1. Install `XApps-1.0.6-thyme-a13.apk` via package manager.
2. Open **LSPosed Manager**, enable **XApps**, and check the recommended scope (System Framework, System UI, Security, Settings, Google, etc.).
3. If root system features (Google power key, Calendar Sync) are required, install the root module directly from XApps settings.
4. Reboot the device.

---

## 6. Uninstallation & Removal

To completely remove XApps:
1. Open your root manager (KernelSU / Magisk / APatch) and remove the `XApps` module.
2. Reboot the phone.
3. All system keys (power button, home handle) automatically revert to stock HyperOS defaults.

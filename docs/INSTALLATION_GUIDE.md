# XApps Android 13 Port — Comprehensive Installation Guide

**Target Hardware:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Operating System:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Android Platform:** Android 13 / API 33 (`Tiramisu`)  
**Architecture:** `arm64-v8a` (Qualcomm Snapdragon 870 5G)  
**Package Version:** `v1.0.6-thyme-a13.2` (`versionName=1.0.6.2`, `versionCode=148`)  

---

## 1. Prerequisites & Environment Checklist

Before installing XApps, verify that your device meets the following technical requirements:

| Component | Minimum Requirement | Recommended Baseline on Mi 10S | Verification Method |
| :--- | :--- | :--- | :--- |
| **Bootloader** | Unlocked | Unlocked | Fastboot status / Developer options |
| **ROM** | HyperOS 1.0 China (Android 13) | `V816.0.4.0.TGACNXM` | Settings -> About Phone -> OS Version |
| **Root Environment** | Magisk v24+ / KernelSU v0.6+ / APatch v10763+ | APatch (`115404`+) / KernelSU / Magisk | Root Manager App Dashboard |
| **Xposed Framework** | LSPosed 2.x (libxposed API 102) | Zygisk Next + LSPosed `v2.2.1` (API 102) | LSPosed Manager Status |
| **Google Services** | Google Play Services & Play Store | Latest stable GMS release | Settings -> Accounts -> Google |

> [!IMPORTANT]
> **Safety Notice:** Installation is completely user-controlled. Upgrading from `v1.0.6-thyme-a13` or `v1.0.6-thyme-a13.1` via `adb install -r` or flashing `XApps-1.0.6.2-thyme-a13.zip` is signature-compatible and preserves existing LSPosed scopes and preferences.

---

## 2. Release Artifacts Overview (`v1.0.6-thyme-a13.2`)

Download or transfer the verified artifacts to your device:

| File Name | File Size | SHA-256 Checksum | Purpose |
| :--- | :--- | :--- | :--- |
| **`XApps-1.0.6.2-thyme-a13.zip`** | 11,357,071 B | `47A641E54CB163B4EC4E195C7D4443DF45267D77808707E98BFA34D38A1E8018` | Unified flashable root module (Multi-ROM, `versionCode=148`) |
| **`XApps-1.0.6.2-thyme-a13.apk`** | 9,135,036 B | `BB0F5DFB87FB52A71F512D0D1DC6FE38DA0DD2EA89898D32391F5E793F7D4CBB` | Standalone release APK (R8-minified, `versionCode=148`) |
| **`XApps-1.0.6.2-thyme-a13-debug.apk`** | 76,413,880 B | `D61492FFACE6814A349A92A48AE3F46D69DAB75F874A374AAF37583C2350147A` | Diagnostic debug APK with symbols |

Verification:
```bash
sha256sum -c SHA256SUMS.txt
```

---

## 3. Installation Methods

### Method 1: Root Module Installation (Recommended)

This method automatically systemizes XGoogle companion components, privapp permissions, Google Calendar sync provider, Android Auto stub, and the XApps management application.

1. **Transfer the Module:**  
   Transfer `XApps-1.0.6.2-thyme-a13.zip` to internal storage (`/sdcard/Download/`).
2. **Flash the Module:**
   - **For Magisk:** Open Magisk -> **Modules** tab -> **Install from storage** -> Select `XApps-1.0.6.2-thyme-a13.zip`.
   - **For KernelSU:** Open KernelSU -> **Modules** tab -> **Install** -> Select `XApps-1.0.6.2-thyme-a13.zip`.
   - **For APatch:** Open APatch -> **Modules** tab -> **Install** -> Select `XApps-1.0.6.2-thyme-a13.zip`.
3. **Execution Verification:**  
   The installation script (`customize.sh`) will automatically:
   - Verify Android 13 baseline (`API >= 33`).
   - Validate architecture (`arm64-v8a`).
   - Copy the Google App into `/system/product/priv-app/GoogleQuickSearchBox` using systemless NoMount merge mode.
   - Install Android Auto system stub and prune obsolete ColorOS DSP hotword overlays on HyperOS.
   - Install `xapps.apk` into system user storage.
4. **Reboot:**  
   Perform a full device restart (not a soft reboot).
5. **LSPosed Scope Configuration:**  
   After boot, open **LSPosed Manager**, navigate to **Modules**, select **XApps**, ensure it is toggled **ON**, and verify the target scopes (detailed in Section 4).

---

### Method 2: Standalone APK Installation (LSPosed Only)

If you only require Xposed hooks (Google Wallet double-press, Maps boundary fix, VoLTE/VoNR icons, Quick Reply, SecurityCenter, Battery Health, Video Toolbox) without system-level Google privapp overlays:

1. Install `XApps-1.0.6.2-thyme-a13.apk` using your favorite file manager or via ADB (in-place upgrade preserves LSPosed scopes):
   ```bash
   adb install -r XApps-1.0.6.2-thyme-a13.apk
   ```
2. Open **LSPosed Manager**.
3. Tap on the **XApps** notification (or dial `*#*#5776733#*#*` under parasitic LSPosed 2.x) and find **XApps** in the modules list.
4. Toggle **Enable Module** to **ON**.
5. Select the recommended scopes listed below.
6. Reboot the phone (required so `system_server` loads updated hooks).

---

## 4. LSPosed Scope Checklist

To ensure all features in XGoogle, XSecurity, and XNotify function properly, ensure the following applications are checked in LSPosed:

- [x] **System Framework** (`android`)
- [x] **System UI** (`com.android.systemui`)
- [x] **Phone Services** (`com.android.phone`) *(required for VoLTE / VoWiFi / VoNR SIM menus)*
- [x] **Google Maps** (`com.google.android.apps.maps`) *(when Maps Timeline / boundary fix is enabled)*
- [x] **Google Wallet** (`com.google.android.apps.walletnfcrel`) *(required when Google Wallet double-press is enabled)*
- [x] **Settings** (`com.android.settings`)
- [x] **Security Center** (`com.miui.securitycenter`)
- [x] **Interconnectivity Service** (`com.milink.service`)
- [x] **Google App** (`com.google.android.googlequicksearchbox`)
- [x] **Find Device** (`com.xiaomi.finddevice`)
- [x] **Joyose** (`com.xiaomi.joyose`)
- [ ] **Optional Privacy Targets** (`com.mobiletools.systemhelper`, `com.miui.systemAdSolution`) *(note: `com.xiaomi.registration` and `com.miui.misightservice` are absent on Mi 10S HyperOS 1.0 China)*

---

## 5. Post-Installation Verification & Configuration

1. **Default Digital Assistant:**  
   Navigate to **Settings** -> **Apps** -> **Manage Apps** -> Triple-dot menu -> **Default Apps** -> **Assist & voice input**. Ensure **Google** is selected.
2. **Power Button Long-Press:**  
   Long-press the physical power button for 0.5s. Google Assistant / Gemini should trigger instead of XiaoAI.
3. **Google Wallet Power Double-Press (`v1.0.6-thyme-a13.1` Hotfix):**  
   Open **XApps** -> **XGoogle** -> **Lock screen shortcuts** -> toggle **Google Wallet** ON (sets `double_click_power_key=launch_QAW_wallet` and GMS HCE `TpHceService`), ensure `com.google.android.apps.walletnfcrel` is in LSPosed scope, and reboot once. Double-press the physical power button (`<300ms`) from lock screen, screen-off, or unlocked screen to open Google Wallet QuickDraw. *(Note: HyperOS's system double-press picker UI `PowerKeyWalletOption` is HyperOS 2+ only; control Wallet double-press directly from XApps. Complete the physical biometric/NFC POS tap check in `docs/PHASE_17_QA_REPORT.md`.)*
4. **VoLTE / VoNR Icons, SIM Menus & Control Center Data Usage (`v1.0.6-thyme-a13.2` Hotfix):**  
   Open **XApps** -> **XSecurity** -> **Network** and toggle **Global VoLTE/VoNR icons**, **SIM VoLTE/VoWiFi menus**, **Per-app network controls**, and **Data usage in Control Center**, then restart SystemUI/Phone (or reboot). Note that Control Center shows monthly mobile data usage on the Mobile Data tile **only while Mobile Data is ON**, and VoNR toggles/icons appear only where hardware and carrier SA VoNR support are present.
5. **Google Maps Location Accuracy (`v1.0.6-thyme-a13.2` Hotfix):**  
   Force-stop Google Maps (`com.google.android.apps.maps`) after upgrading (and reboot once for `system_server` `GeocoderProxy` updates). Outside Mainland China + Hainan (including Vietnam, HK, Macao, and Taiwan), Maps receives unperturbed WGS-84 coordinates matching other navigation apps.
6. **Battery Health:**  
   Open **SecurityCenter** -> **Battery**. Authentic hardware battery health capacity and cycles are displayed directly from hardware sysfs.
7. **Video Toolbox:**  
   Open **Settings** -> **Special Features** -> **Video Toolbox**. Enable the sidebar; notice the 50-app dock capacity and "Play video sound with screen off" option.
8. **Universal Notification Interconnectivity (XNotify):**  
   If paired with a Xiaomi tablet, open the tablet's interconnectivity settings; all phone applications are visible and syncable with rich icons and inline quick reply.

---

## 6. KernelSU & Special Module Compatibility Notes

- **KernelSU Metamodule:** On newer KernelSU builds where overlayfs is strictly managed, install **Hybrid Mount** if `/product` overlay files are not visible after reboot.
- **Zygisk Implementation:** Ensure **Zygisk Next** or native Zygisk is active in your root manager for LSPosed to load.

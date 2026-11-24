# XApps Android 13 Port — Comprehensive Installation Guide

**Target Hardware:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Operating System:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Android Platform:** Android 13 / API 33 (`Tiramisu`)  
**Architecture:** `arm64-v8a` (Qualcomm Snapdragon 870 5G)  
**Package Version:** `v1.0.6-thyme-a13`  

---

## 1. Prerequisites & Environment Checklist

Before installing XApps, verify that your device meets the following technical requirements:

| Component | Minimum Requirement | Recommended Baseline on Mi 10S | Verification Method |
| :--- | :--- | :--- | :--- |
| **Bootloader** | Unlocked | Unlocked | Fastboot status / Developer options |
| **ROM** | HyperOS 1.0 China (Android 13) | `V816.0.4.0.TGACNXM` | Settings -> About Phone -> OS Version |
| **Root Environment** | Magisk v24+ / KernelSU v0.6+ / APatch v0.10+ | KernelSU v0.9+ or Magisk v26.4+ | Root Manager App Dashboard |
| **Xposed Framework** | LSPosed v1.9.2+ (API 102/103) | LSPosed Zygisk Release | LSPosed Manager Status |
| **Google Services** | Google Play Services & Play Store | Latest stable GMS release | Settings -> Accounts -> Google |

> [!IMPORTANT]
> **Safety Notice:** Per strict project orchestration rules, **no automatic flashing, pushing, or device state alterations are performed**. The installation is completely user-controlled.

---

## 2. Release Artifacts Overview

Download or transfer the verified artifacts to your device:

| File Name | File Size | SHA-256 Checksum | Purpose |
| :--- | :--- | :--- | :--- |
| **`XApps-1.0.6-thyme-a13.zip`** | 11,412,895 B | `D5A05FA753BB4367A498072A256B0086CB73AB4DF2B0C338C37F7AFC7F21ACAA` | Unified flashable root module (Multi-ROM) |
| **`XApps-1.0.6-thyme-a13.apk`** | 9,153,092 B | `D7B9C1679AAF0D5A4DACF1B8F9B353F129CAE1AA9F93AA7D15FA218AB1E57150` | Standalone release APK (R8-minified) |
| **`XApps-1.0.6-thyme-a13-debug.apk`** | 76,382,924 B | `BDFF61739BC467F70FDE5521BD21D798434155B3592692408EC3614D696C2277` | Diagnostic debug APK with symbols |

Verification:
```bash
sha256sum -c SHA256SUMS.txt
```

---

## 3. Installation Methods

### Method 1: Root Module Installation (Recommended)

This method automatically systemizes XGoogle companion components, privapp permissions, Google Calendar sync provider, Android Auto stub, and the XApps management application.

1. **Transfer the Module:**  
   Transfer `XApps-1.0.6-thyme-a13.zip` to internal storage (`/sdcard/Download/`).
2. **Flash the Module:**
   - **For Magisk:** Open Magisk -> **Modules** tab -> **Install from storage** -> Select `XApps-1.0.6-thyme-a13.zip`.
   - **For KernelSU:** Open KernelSU -> **Modules** tab -> **Install** -> Select `XApps-1.0.6-thyme-a13.zip`.
   - **For APatch:** Open APatch -> **Modules** tab -> **Install** -> Select `XApps-1.0.6-thyme-a13.zip`.
3. **Execution Verification:**  
   The installation script (`customize.sh`) will automatically:
   - Verify Android 13 baseline (`API >= 33`).
   - Validate architecture (`arm64-v8a`).
   - Copy the Google App into `/system/product/priv-app/GoogleQuickSearchBox` using systemless NoMount merge mode.
   - Install Android Auto system stub and hotword enrollment libraries.
   - Install `xapps.apk` into system user storage.
4. **Reboot:**  
   Perform a full device restart (not a soft reboot).
5. **LSPosed Scope Configuration:**  
   After boot, open **LSPosed Manager**, navigate to **Modules**, select **XApps**, ensure it is toggled **ON**, and verify the target scopes (detailed in Section 4).

---

### Method 2: Standalone APK Installation (LSPosed Only)

If you only require Xposed hooks (Quick Reply, SecurityCenter, Battery Health, Video Toolbox) without system-level Google privapp overlays:

1. Install `XApps-1.0.6-thyme-a13.apk` using your favorite file manager or via ADB:
   ```bash
   adb install XApps-1.0.6-thyme-a13.apk
   ```
2. Open **LSPosed Manager**.
3. Tap on the **XApps** notification or find **XApps** in the modules list.
4. Toggle **Enable Module** to **ON**.
5. Select the recommended scopes listed below.
6. Reboot the phone.

---

## 4. LSPosed Scope Checklist

To ensure all features in XGoogle, XSecurity, and XNotify function properly, ensure the following applications are checked in LSPosed:

- [x] **System Framework** (`android`)
- [x] **System UI** (`com.android.systemui`)
- [x] **Settings** (`com.android.settings`)
- [x] **Security Center** (`com.miui.securitycenter`)
- [x] **Interconnectivity Service** (`com.milink.service`)
- [x] **Google App** (`com.google.android.googlequicksearchbox`)
- [x] **Find Device** (`com.xiaomi.finddevice`)
- [x] **Joyose** (`com.xiaomi.joyose`)

---

## 5. Post-Installation Verification & Configuration

1. **Default Digital Assistant:**  
   Navigate to **Settings** -> **Apps** -> **Manage Apps** -> Triple-dot menu -> **Default Apps** -> **Assist & voice input**. Ensure **Google** is selected.
2. **Power Button Long-Press:**  
   Long-press the physical power button for 0.5s. Google Assistant / Gemini should trigger instead of XiaoAI.
3. **Battery Health:**  
   Open **SecurityCenter** -> **Battery**. Authentic hardware battery health capacity and cycles are displayed directly from hardware sysfs.
4. **Video Toolbox:**  
   Open **Settings** -> **Special Features** -> **Video Toolbox**. Enable the sidebar; notice the 50-app dock capacity and "Play video sound with screen off" option.
5. **Universal Notification Interconnectivity (XNotify):**  
   If paired with a Xiaomi tablet, open the tablet's interconnectivity settings; all phone applications are visible and syncable with rich icons and inline quick reply.

---

## 6. KernelSU & Special Module Compatibility Notes

- **KernelSU Metamodule:** On newer KernelSU builds where overlayfs is strictly managed, install **Hybrid Mount** if `/product` overlay files are not visible after reboot.
- **Zygisk Implementation:** Ensure **Zygisk Next** or native Zygisk is active in your root manager for LSPosed to load.

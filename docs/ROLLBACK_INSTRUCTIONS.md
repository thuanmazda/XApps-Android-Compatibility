# XApps Android 13 Port — Complete Rollback & Uninstallation Instructions

**Target Hardware:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Operating System:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Android Platform:** Android 13 / API 33 (`Tiramisu`)  
**Policy:** Non-destructive rollback; zero user data loss.  

---

## 1. Overview

Because XApps operates **100% systemlessly** via Magisk / KernelSU / APatch root overlays and LSPosed runtime hooks, rolling back to stock Xiaomi HyperOS 1.0 is completely safe, reversible, and non-destructive.

Neither system partitions nor user data (`/data/data`, photos, messages, apps) are modified or erased during rollback.

---

## 2. Standard Rollback Procedure (Via Root Manager)

### Step 1: Remove the Root Module
1. Open your root manager application (**KernelSU**, **Magisk**, or **APatch**).
2. Navigate to the **Modules** tab.
3. Locate **XApps** and tap the **Remove** (trash icon) button.
4. The background uninstallation script (`uninstall.sh`) executes immediately:
   - Restores the original long-press power button setting from `/data/adb/xgoogle_keys_backup`.
   - Restores the original long-press home gesture setting.
   - Cleans up temporary `/data/adb/xgoogle_*` flags.
   - Automatically uninstalls the XApps management application (`io.github.leekin2.xapps`).

### Step 2: Reboot the Device
1. Perform a full system reboot from the power menu.
2. Upon restart:
   - Magisk / KernelSU unmounts all module overlays (`/system/product/priv-app/`, permissions, sysconfigs).
   - Long-pressing the physical power button defaults back to **XiaoAI** (or stock power menu).
   - Long-pressing the navigation handle defaults back to **XiaoAI Screen Identification**.
   - Notifications and SystemUI quick reply boxes revert to stock HyperOS behavior.

---

## 3. Alternative Rollback Procedure (Standalone APK Only)

If you only installed the standalone APK without the root module:
1. Open **LSPosed Manager**.
2. Go to **Modules** -> Select **XApps** -> Toggle the module switch to **OFF**.
3. Open **Settings** -> **Apps** -> **Manage Apps** -> Locate **XApps** -> Tap **Uninstall**.
4. Reboot the phone.

---

## 4. Emergency Hardware Rollback (Safe Mode)

If your device is stuck in a bootloop or SystemUI is unresponsive, use hardware Safe Mode to disable all modules without a computer:

### Magisk Safe Mode:
1. Hold the **Power** button for 10 seconds to shut down the device.
2. Press **Power** to turn the phone on.
3. As soon as the "MI" logo appears, press and hold **Volume Down** until the lockscreen appears.
4. Magisk will enter Safe Mode and disable all active modules.
5. Open the Magisk app, remove **XApps**, and reboot normally.

### KernelSU Safe Mode:
1. Turn off the device.
2. Turn on the phone. As soon as the "MI" logo appears, repeatedly press **Volume Down** more than 3 times within 5 seconds.
3. KernelSU enters Safe Mode.
4. Open the KernelSU manager app, toggle **XApps** OFF, and reboot normally.

### APatch Safe Mode:
1. Hold **Volume Down** during initial boot to trigger APatch emergency mode.
2. Open the APatch manager app and remove the module.

---

## 5. ADB Emergency Rollback Commands

If your device is connected to a computer with ADB enabled:

```bash
# 1. Disable the module immediately via ADB root
adb wait-for-device
adb shell su -c "touch /data/adb/modules/xapps/disable"

# 2. Or delete the module completely
adb shell su -c "rm -rf /data/adb/modules/xapps"

# 3. Manually restore power button to XiaoAI
adb shell su -c "settings put system long_press_power_key launch_voice_assistant"

# 4. Manually restore navigation handle to XiaoAI Screen Identification
adb shell su -c "settings put system long_press_home_key launch_xiaoai_screen_identification"

# 5. Remove XApps management application
adb shell su -c "pm uninstall io.github.leekin2.xapps"

# 6. Reboot device
adb reboot
```

---

## 6. Verification of Stock State Post-Rollback

To verify that your device has completely returned to stock HyperOS 1.0 China behavior:
1. **Power Button:** Long-press power button triggers XiaoAI voice prompt.
2. **Settings -> Apps:** `io.github.leekin2.xapps` is absent from installed apps.
3. **Root Manager:** `xapps` is absent from the modules list.
4. **LSPosed:** `XApps` is absent from the modules list.

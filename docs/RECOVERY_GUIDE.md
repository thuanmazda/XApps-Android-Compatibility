# XApps Android 13 Port — Recovery & Removal Guide

**Target Hardware:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Operating System:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Android Platform:** Android 13 / API 33 (`Tiramisu`)  
**Architecture:** `arm64-v8a`  

---

## 1. Safety Principles & Architecture Isolation

The XApps Android 13 port was engineered with strict non-destructive isolation:
- **Zero Boot Image Modifications:** Does not alter `boot.img`, `dtbo.img`, or `vendor_boot.img`.
- **Zero System Partition Modifications:** Operates 100% systemlessly via Magisk / KernelSU / APatch overlay mounts.
- **Protected Hook Interception:** All LSPosed hooks run under `ExceptionMode.PROTECTIVE`. An unhandled exception inside any hook fails gracefully without crashing System Server or System UI.
- **Stock Key Backups:** Power key and navigation handle gestures are backed up to `/data/adb/xgoogle_keys_backup` before any substitution occurs, allowing 100% clean restoration.
- **User Data Preservation:** Neither uninstallation nor recovery actions erase user application databases or personal data.

---

## 2. Emergency Recovery (Bootloop Prevention)

If your device encounters boot issues, crashes during boot, or unexpected system behavior:

### Method 1: Root Manager Hardware Safe Mode (No PC Required)

All modern Android root solutions feature built-in hardware key detection to disable modules:

- **For Magisk:**
  1. Force power off your Mi 10S by holding the **Power** button for 10 seconds.
  2. Power on the phone. As soon as the "MI" logo appears, press and hold the **Volume Down** button until the system finishes booting.
  3. Magisk will detect safe mode and disable all active modules.
  4. Open the Magisk app, remove or disable the **XApps** module, and reboot normally.

- **For KernelSU:**
  1. Force power off the phone.
  2. Power on the phone. When the "MI" logo appears, press **Volume Down** repeatedly (more than 3 times) within 5 seconds.
  3. KernelSU enters Safe Mode; all modules in `/data/adb/modules/` are unmounted.
  4. Open KernelSU, toggle **XApps** OFF, and restart the device.

- **For APatch:**
  1. Hold **Volume Down** during initial boot to trigger APatch safe mode.
  2. Modules are disabled automatically. Open APatch manager and remove the module.

---

### Method 2: Custom Recovery (TWRP / OrangeFox)

If you have a custom recovery installed:
1. Boot into Recovery by holding **Power + Volume Up**.
2. Tap **Advanced** -> **File Manager** (or **Terminal**).
3. Navigate to `/data/adb/modules/xapps`.
4. Delete the entire directory `/data/adb/modules/xapps` or create a file named `disable`:
   ```bash
   touch /data/adb/modules/xapps/disable
   ```
5. Reboot to system.

---

### Method 3: ADB Shell Recovery (Root Shell Available)

If your device is booted but SystemUI is crashing or unresponsive:
1. Connect the phone to your computer via USB.
2. In terminal / command prompt:
   ```bash
   adb wait-for-device
   adb shell su -c "touch /data/adb/modules/xapps/disable"
   adb reboot
   ```
   Or to remove the module completely:
   ```bash
   adb shell su -c "rm -rf /data/adb/modules/xapps"
   adb reboot
   ```

---

## 3. Standard Uninstallation Procedure

To cleanly remove XApps and return all system settings to stock defaults:

### Step 1: Root Manager Module Removal
1. Open your root manager application (**KernelSU**, **Magisk**, or **APatch**).
2. Go to the **Modules** tab.
3. Locate **XApps** and tap **Remove** (trash icon).
4. Do not immediately force kill the app; the module's `uninstall.sh` script executes in the background.

### Step 2: What `uninstall.sh` Does Automatically
- Restores original `long_press_power_key` and `long_press_home_key` from `/data/adb/xgoogle_keys_backup`.
- Restores `double_click_power_key` (Wallet trigger) from backup or defaults.
- Resets app compatibility flags (`am compat reset 255038118`).
- Cleans up temporary synchronization files (`/data/adb/xgoogle_*`).
- Uninstalls `io.github.leekin2.xapps`.
- **Preserves all user data:** User voice models, contacts, calendar entries, and settings databases are intentionally left intact.

### Step 3: Reboot Device
Perform a full reboot. After reboot:
- Power button long-press defaults back to XiaoAI.
- Navigation gesture handle reverts to stock screen identification.
- SystemUI quick reply and notification sync revert to standard HyperOS China ROM behavior.

---

## 4. Manual Fallback Reset Commands

If for any reason you need to manually restore the stock Xiaomi HyperOS power key and home gesture bindings via ADB or terminal:

```bash
# Restore Power Button to XiaoAI
adb shell su -c "settings put system long_press_power_key launch_voice_assistant"

# Restore Navigation Handle to XiaoAI Screen Identification
adb shell su -c "settings put system long_press_home_key launch_xiaoai_screen_identification"

# Restore Double Click Power Key to None
adb shell su -c "settings put system double_click_power_key none"

# Remove XApps application
adb shell su -c "pm uninstall io.github.leekin2.xapps"
```

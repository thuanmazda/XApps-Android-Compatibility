# Phase 9: Root Module Inventory & Structural Security Audit

**Project:** XApps Android 13 Port  
**Target Device:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Operating System:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Platform Baseline:** Android 13 / API 33 (`Tiramisu`)  
**Module Identifier:** `xapps` (v1.0.6-thyme-a13 / versionCode: 1006)  
**Execution Policy:** Strict security audit; no root hiding or detection bypass.

---

## 1. Executive Summary

This document provides a comprehensive component-by-component inventory and technical audit of the XApps companion root module (`XApps-1.0.6-thyme-a13.zip` / `/data/adb/modules/xapps`).

The audit investigates:
1. Every executable script, configuration payload, and binary asset installed by the module.
2. The filesystem mount overlays introduced onto the Android `/system` hierarchy.
3. System settings and property changes made during installation and boot.
4. Legacy, obsolete, or redundant components carried over from multi-vendor upstream code that are inapplicable or counterproductive on Xiaomi HyperOS 1.0 China.

---

## 2. Complete Module Component Inventory

```
/data/adb/modules/xapps/
├── module.prop                                [Module metadata for root manager]
├── module.prop.base                           [Template copy for dynamic description updates]
├── customize.sh                               [Magisk/KSU/APatch installation life-cycle script]
├── common.sh                                  [Shared setup helpers & LSPosed scope writer]
├── post-fs-data.sh                            [Early boot trigger: handles NoMount/.replace]
├── mount-google.sh                            [Overlay management for systemized Google app]
├── service.sh                                 [Late boot daemon / boot-completed dispatcher]
├── boot-completed.sh                          [Post-boot settings & permission configuration]
├── grant-google.sh                            [AppOps & runtime permission granter for GMS]
├── systemize-aa.sh                            [Dynamic Android Auto privapp allowlist generator]
├── setup.sh                                   [ColorOS DSP voice keyphrase model provisioner]
├── status.sh                                  [Live module status & diagnostic description generator]
├── prepare-audio.sh                           [ColorOS audio resourcemanager XML patcher]
├── patch-audio.awk                            [AWK parser for audio config manipulation]
├── hotword-status.awk                         [AWK parser for voiceinteraction dumpsys]
├── androidauto-permissions.txt                [Static fallback allowlist for Android Auto]
├── uninstall.sh                               [Non-destructive removal & settings restoration]
├── calendar/
│   ├── GoogleCalendarSyncAdapter.apk          [Google Calendar sync provider (3.1 MB)]
│   └── sync-setup.dex                         [Account sync trigger helper (3.3 KB)]
├── META-INF/
│   └── com/google/android/
│       ├── update-binary                      [Standard BusyBox shell script installer]
│       └── updater-script                     [Dummy '#MAGISK' directive]
└── system/
    ├── priv-app/
    │   └── GoogleQuickSearchBox/
    │       └── .replace                       [Magic mount marker for Google systemization]
    └── product/
        ├── framework/
        │   └── com.android.hotwordenrollment.common.util.jar   [Hotword framework library]
        ├── priv-app/
        │   ├── AndroidAutoStub/
        │   │   └── AndroidAutoStub.apk                         [System stub for Android Auto]
        │   ├── HotwordEnrollmentXGoogle/
        │   │   └── HotwordEnrollmentXGoogleHEXAGON_WIDEBAND.apk [DSP enrollment APK]
        │   └── HotwordEnrollmentYGoogle/
        │       └── HotwordEnrollmentYGoogleHEXAGON_WIDEBAND.apk [DSP enrollment APK]
        └── etc/
            ├── default-permissions/
            │   └── default-permissions-xgoogle.xml
            ├── permissions/
            │   ├── privapp-permissions-xgoogle-androidauto.xml
            │   ├── privapp-permissions-xgoogle-gms-international.xml
            │   ├── privapp-permissions-xgoogle-google-audio.xml
            │   ├── privapp-permissions-xgoogle-hotword.xml
            │   ├── split-permissions-xgoogle.xml
            │   └── xgoogle-hyperos.xml
            └── sysconfig/
                ├── xgoogle-d2d-cable-migration.xml
                ├── xgoogle-google.xml
                └── xgoogle-hotword-library.xml
```

---

## 3. Detailed Component Analysis

### 3.1 Installation Scripts
- **`customize.sh`:**
  - Enforces `API >= 33` architecture gate.
  - Automatically installs embedded `xapps.apk` into user partition via `pm install -r` if flashed from recovery or root manager.
  - Ticks LSPosed scope via `ScopeWriter` if LSPosed SQLite database `/data/adb/lspd/config/modules_config.db` is present.
  - Retires legacy modules (`coogle_companion`, `xgoogle_companion`).
  - Performs Google systemization by copying installed `com.google.android.googlequicksearchbox` split APKs from `/data/app` into `$MODPATH/system/priv-app/GoogleQuickSearchBox/`.
  - Sets filesystem permissions (`0755` for scripts, `0644` for files).
- **`common.sh`:**
  - Manages `copy_prefs()` to preserve user configurations from prior standalone modules.
  - Manages `retire_old_apps()` to prevent duplicate hooking.
  - Executes `app_process io.github.leekin2.xapps.ScopeWriter` using Android runtime.

### 3.2 Boot Scripts & Daemons
- **`post-fs-data.sh`:**
  - Executes during early boot prior to Zygote initialization.
  - Inspects metamodule `/data/adb/metamodule` (e.g., NoMount / Magic Mount) and toggles `.replace` in `GoogleQuickSearchBox` directory.
- **`service.sh`:**
  - Runs in background during boot.
  - Detects KernelSU / APatch / Magisk environment.
  - Waits for `getprop sys.boot_completed` to equal `1`, then executes `boot-completed.sh`.
- **`boot-completed.sh`:**
  - Modifies system settings for power button (`long_press_power_key -> launch_google_search`) and navigation handle (`long_press_home_key -> launch_google_search`).
  - Disables DSP enrollment apps (`pm disable-user --user 0 com.android.hotwordenrollment.xgoogle` & `okgoogle`) on HyperOS.
  - Triggers `systemize-aa.sh` to update Android Auto permission allowlists.
  - Calls `grant-google.sh` to grant runtime permissions and appops to Google packages.
  - Monitors `dumpsys voiceinteraction` up to 3 times (30-second sleep intervals) and restarts Google app if `mService=null`.

---

## 4. Identification of Redundant, Obsolete & Incompatible Components

A critical finding of this audit is that upstream XApps was originally developed as a multi-ROM hybrid (supporting ColorOS, OxygenOS, and HyperOS/MIUI). Consequently, the upstream module bundled several components that are **entirely obsolete, redundant, or incompatible with Xiaomi HyperOS 1.0 China on the Snapdragon 870**:

| Component Path | Upstream Target | Status on Mi 10S HyperOS 1.0 | Action / Recommendation |
| :--- | :--- | :--- | :--- |
| `HotwordEnrollmentXGoogle/` | ColorOS / AOSP Qualcomm DSP | **INCOMPATIBLE / DISABLED** | Upstream script explicitly disables this at boot on HyperOS because Qualcomm DSP hardware offloading conflicts with XiaoAI audioflinger and crashes Google Assistant. |
| `HotwordEnrollmentYGoogle/` | ColorOS / AOSP Qualcomm DSP | **INCOMPATIBLE / DISABLED** | Explicitly disabled at boot on HyperOS. Mounting this APK wastes partition space and triggers unnecessary SELinux contexts. |
| `com.android.hotwordenrollment.common.util.jar` | Hotword framework library | **OBSOLETE** | Only needed by the disabled DSP enrollment APKs above. |
| `prepare-audio.sh` & `patch-audio.awk` | ColorOS audio resourcemanager | **INAPPLICABLE** | Tries to patch `/odm/etc/resourcemanager.xml`. `status.sh` lines 31-33 specifically notes: *"HyperOS keeps its own audio config elsewhere (and already enables HOTWORD_VOICE_UI), so the ColorOS audio patch is not applicable there."* |
| `setup.sh` | ColorOS voice keyphrase enrollment | **SKIPPED** | `boot-completed.sh` explicitly gates: `if [ -z "$(getprop ro.mi.os.version.name)" ]; then setup.sh; fi`. It is never executed on HyperOS. |
| `calendar/GoogleCalendarSyncAdapter.apk` | China ROM convenience | **DECOUPLED** | A convenience APK to sync Google Calendar with MIUI calendar; not required for XGoogle, XSecurity, or XNotify core hooking. |
| `privapp-permissions-xgoogle-hotword.xml` | Privapp allowlist for DSP | **OBSOLETE** | Grants permissions for disabled DSP APKs. |
| `xgoogle-hotword-library.xml` | Sysconfig for hotword jar | **OBSOLETE** | Declares library for disabled hotword jar. |

---

## 5. Security & Permission Scope Analysis

### 5.1 Priv-App Permission Allow-Lists (`system/product/etc/permissions/`)
- `privapp-permissions-xgoogle-gms-international.xml`:
  - Contains privileged permission declarations for `com.google.android.gms`, `com.google.android.gsf`, `com.android.vending`, `com.google.android.googlequicksearchbox`.
  - Required because China HyperOS base image omits international priv-app allowlists for Google packages. Without this file, moving Google app to `/system/priv-app` would cause bootloops on Android 13 (`PrivappPermissionsEnforcement`).
- `privapp-permissions-xgoogle-androidauto.xml`:
  - Allow-lists privileged permissions for Android Auto projection. Dynamically updated by `systemize-aa.sh`.
- `xgoogle-hyperos.xml`:
  - Declares system features (`android.software.device_admin`, `android.hardware.audio.output`, etc.) to align China ROM with international feature sets. Also acts as the sentinel file checked by `CompanionInstaller.java` to verify mount status.

### 5.2 System Modifications Performed at Boot
The root module alters the following system states:
1. `Settings.System.putString("long_press_power_key", "launch_google_search")`
2. `Settings.System.putString("long_press_home_key", "launch_google_search")`
3. `Settings.System.putString("double_click_power_key", "launch_QAW_wallet")`
4. `bmgr activate true` (enables backup service)
5. `appops set <pkg> <op> allow` (allows MIUI-specific background start / auto-start appops for Google services)
6. `pm grant` for standard runtime permissions of Google apps.

---

## 6. Audit Conclusion

The XApps companion root module serves two distinct purposes:
1. **Systemizing Google Services:** Allowing Google Quick Search Box, GMS, and Android Auto to obtain privileged permissions on China ROMs that lack native Google integration.
2. **Global Key Redirection:** Modifying system settings for the power button and home gesture so they launch Google Search instead of XiaoAI.

However, carrying obsolete ColorOS DSP audio overlays and enrollment APKs creates unnecessary filesystem changes and mount points. Eliminating these components on HyperOS (as validated in `customize.sh`) significantly hardens and streamlines the module without impacting any user functionality.

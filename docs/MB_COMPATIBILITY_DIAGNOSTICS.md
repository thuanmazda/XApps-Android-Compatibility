# Phase 9: Security Diagnostics & Mobile Banking (MB) Compatibility Audit

**Project:** XApps Android 13 Compatibility Port  
**Target Hardware:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Operating System:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Android Platform Baseline:** Android 13 / API 33 (`Tiramisu`)  
**Architecture:** `arm64-v8a` (Qualcomm Snapdragon 870 5G)  
**Strict Policy:** Never implement root hiding, detection bypass, integrity spoofing, or banking evasion.

---

## 1. Executive Summary

This diagnostic audit evaluates the exact security posture, filesystem alterations, and runtime behaviors introduced by XApps on Android 13 HyperOS 1.0 China.

It specifically analyzes how these changes interact with high-security environments, such as **Mobile Banking (MB)** applications, financial clients, and enterprise work profiles, which enforce strict device integrity checks (e.g., Promon SHIELD, DexProtector, AppSealing, Arxan/Digital.ai, Zimperium).

> [!IMPORTANT]
> **COMPLIANCE & INTEGRITY DIRECTIVE**  
> In accordance with project policy, this investigation **does not** implement or propose mechanisms to hide root, forge Play Integrity / SafetyNet verdicts, tamper with banking application memory, or bypass security controls.  
> The sole objective is **objective diagnostic transparency**: determining which modifications are essential vs unnecessary, and analyzing whether reducing system impact improves overall software compatibility without circumventing security frameworks.

---

## 2. Security Diagnostic Baseline

### 2.1 Root Manager Implementations & Mount Mechanics
The companion root module is engineered to operate across the three major contemporary Android root managers:

| Root Manager | Implementation Architecture | Mount Mechanism | File Visibility in `/proc/mounts` |
| :--- | :--- | :--- | :--- |
| **KernelSU** | In-kernel syscall interception (`sys_prctl`, `execve`) | Mount namespaces; Metamodule (OverlayFS / Metamount) | Overlay visible under `/proc/self/mountinfo` unless isolated in unshared namespace |
| **Magisk** | Userspace `magiskd` daemon & `init` hijacking | Magic Mount (tmpfs bind-mount mirrors) or OverlayFS | Direct bind-mount entries for every modified directory in `/system/priv-app` & `/product` |
| **APatch** | KernelPatch framework (`superkey` dispatch) | Bind mounts and OverlayFS via `apd` | Overlays and bind mounts reflected in active mountinfo |

### 2.2 Filesystem Mount Status
When installed, the companion root module introduces the following filesystem mounts over the Android system partition:
1. `/system/priv-app/GoogleQuickSearchBox` -> Overlaid with the split APKs of Google App (`base.apk` + config splits).
2. `/system/product/priv-app/AndroidAutoStub` -> Overlaid with `AndroidAutoStub.apk` (if enabled).
3. `/system/product/framework` -> Overlaid with `com.android.hotwordenrollment.common.util.jar` (pruned on HyperOS).
4. `/system/product/etc/permissions` -> Overlaid with 6 privapp allowlist XMLs.
5. `/system/product/etc/sysconfig` -> Overlaid with 3 sysconfig XMLs.

### 2.3 System Properties & System Settings
- **System Properties (`getprop` / `setprop`):**
  - XApps **does not** alter or spoof any read-only (`ro.*`) properties.
  - `ro.build.type`, `ro.build.tags`, `ro.debuggable`, `ro.secure`, and `ro.boot.verifiedbootstate` remain strictly unaltered.
  - XApps does not spoof device fingerprints or hardware models.
- **System Settings (`Settings.System`):**
  - Modifies `long_press_power_key` -> set to `launch_google_search`.
  - Modifies `long_press_home_key` -> set to `launch_google_search`.
  - Modifies `double_click_power_key` -> set to `launch_QAW_wallet`.
- **System Services:**
  - Invokes `bmgr activate true` to enable Android backup manager.
  - Grants MIUI AppOps (`appops set <pkg> <op> allow`) for background start and autostart to Google apps.

### 2.4 SELinux Enforcement State
- The device remains in **Enforcing** mode (`getenforce` returns `Enforcing`).
- All mounted module files receive valid SELinux contexts during `customize.sh` via `set_perm_recursive 0 0 0755 0644` and `chcon --reference`.
- Because contexts are assigned to match system partition standards (`u:object_r:system_file:s0`), standard AOSP operations do not generate SELinux audit denials.

### 2.5 LSPosed Scope & Process Activation
- XApps is an LSPosed modern module using Zygisk hooking.
- Activated target processes (recommended scope):
  1. `android` (`system_server`)
  2. `com.android.systemui` (SystemUI)
  3. `com.miui.securitycenter` (Security Center)
  4. `com.android.camera` (Camera)
  5. `com.google.android.gms` (Google Play Services)
  6. `com.google.android.googlequicksearchbox` (Google App)
- **Zero Third-Party App Injections:** Neither banking applications, browsers, nor communication apps are included in the LSPosed scope.

---

## 3. Mobile Banking (MB) Compatibility Investigation

### 3.1 Security Heuristics Employed by Banking Applications
Mobile banking applications use sophisticated client-side security SDKs that scan for signs of device compromise. These SDKs typically check:

```
┌────────────────────────────────────────────────────────────────────────┐
│                   Banking App Client-Side Security SDK                 │
├───────────────────────┬────────────────────────┬───────────────────────┤
│    Partition Checks   │     Process Checks     │    Behavior Checks    │
├───────────────────────┼────────────────────────┼───────────────────────┤
│ • /proc/self/mountinfo│ • TracerPid in status  │ • Accessibility Abuse │
│ • Tampered priv-app   │ • /proc/self/maps hook │ • Overlay windows     │
│ • OverlayFS artifacts │ • su binary in PATH    │ • Debugger attached   │
│ • Unexpected APKs     │ • Unknown zygote child │ • Keylogger hooks     │
└───────────────────────┴────────────────────────┴───────────────────────┘
```

1. **Mountinfo & Partition Tampering:**
   - Banking SDKs parse `/proc/self/mountinfo` looking for bind-mounts or overlayfs entries pointing to `/system`, `/vendor`, or `/product`.
   - The presence of `.replace` or custom directories under `/system/priv-app/GoogleQuickSearchBox` can trigger a "Modified System Partition" flag.
2. **Framework Hook Detection:**
   - In-memory inspection of `/proc/self/maps` looking for `lspd.so`, `libxposed.so`, or known hook signatures.
   - Because XApps **does not scope banking apps**, LSPosed does not inject into the banking app's memory space.
3. **AppOps & System Settings Inconsistencies:**
   - Some banking apps inspect global settings or accessibility flags. The modification of `long_press_power_key` is typically ignored, but broad `appops set` commands or global package grants can be monitored.

### 3.2 Impact Analysis: Is the Root Module Essential for XApps?

An essential inquiry of this audit is: **Does XApps strictly require the root companion module to provide its core functionality?**

The technical answer is **NO**:

| Subsystem | Module Feature Scope | Root Module Required? | Technical Reason |
| :--- | :--- | :---: | :--- |
| **XSecurity** | All 22 features (Joyose GPU tuner, sysfs battery health, VoLTE/VoNR unmask, Video Toolbox dock, Find Device geocoder, FlagSecure unlock) | **NO** | Operates 100% via LSPosed hooks in `system_server`, `SystemUI`, and `SecurityCenter`. Zero dependence on `/system` partition overlays. |
| **XNotify** | All features (notification sync, RemoteInput quick reply styling, Wi-Fi IconServer, AppCatalog chunking) | **NO** | Operates 100% via standard `NotificationListenerService` and `SystemUI` hooks. Zero dependence on `/system` partition overlays. |
| **XGoogle** | Google Lens Camera Integration | **NO** | Hooks `com.android.camera` via DexKit. Zero root module dependency. |
| **XGoogle** | Google Wallet HCE Role & Preview | **NO** | Standard Android `RoleManager` and `SystemUI` hooks. |
| **XGoogle** | Assistant & Circle to Search Hooks | **NO** | Intercepts gestures via `PhoneWindowManager` and `SystemUI`. Can operate without root settings modifications. |
| **XGoogle** | Google App Priv-App Systemization | **YES** | Requires `/system/priv-app/GoogleQuickSearchBox` overlay to grant Google App system privileges on China ROM. |
| **XGoogle** | Android Auto Wireless Projection | **YES** | Requires `/system/product/priv-app/AndroidAutoStub` to act as system head unit projection host. |
| **XGoogle** | International GMS Privapp Allow-Lists | **YES** | Requires `/system/product/etc/permissions/` to allow privileged GMS APIs. |

### 3.3 Identification of Unnecessary System Modifications
1. **Obsolete DSP Hotword APKs:** Upstream bundled two Qualcomm DSP APKs (`HotwordEnrollmentXGoogle` and `HotwordEnrollmentYGoogle`) that are actively disabled on HyperOS. Mounting them creates 2 unnecessary priv-app directories in `/system/product/priv-app/`.
2. **ColorOS Audio Overlay:** Upstream `prepare-audio.sh` attempts to patch `/odm/etc/resourcemanager.xml`. This is irrelevant on HyperOS and introduces an unwanted ODM overlay mount.
3. **Redundant Polling in Boot Scripts:** `boot-completed.sh` executes 3 background checks with 30-second sleep cycles to monitor `dumpsys voiceinteraction`.

---

## 4. Banking Compatibility Assessment

> [!CAUTION]
> **IMPORTANT NOTICE REGARDING BANKING APP COMPATIBILITY**  
> We do not claim that XApps is compatible with all mobile banking applications, nor do we attempt to evade root detection mechanisms:
> - Root detection in banking applications is fundamentally triggered by the **presence of root itself** (unlocked bootloader, `su` binary, root manager APK, active KernelSU/Magisk/APatch mounts), **not** by XApps code.
> - XApps does not inject into any banking applications, does not modify banking app memory, and does not alter financial transactions.
> - For users who require strict device integrity for banking applications, **APK-Only Mode** (running XApps solely as an LSPosed module without mounting the root companion module) eliminates 100% of the filesystem partition overlays, drastically minimizing the system footprint.

---

## 5. Summary Table: Essential vs Non-Essential Module Artifacts

| Component | Essential for XApps? | Safe to Remove/Disable? | Impact on System Security State |
| :--- | :---: | :---: | :--- |
| `system/priv-app/GoogleQuickSearchBox` | Optional (Only for systemized Google) | Yes (In APK-only mode) | High (Modifies system priv-app mount) |
| `system/product/priv-app/AndroidAutoStub` | Optional (Only for Android Auto) | Yes (If Auto not needed) | Medium (Adds system priv-app mount) |
| `HotwordEnrollmentXGoogle / YGoogle` | **NO (Obsolete on HyperOS)** | **YES (Removed in Phase 9)** | Unnecessary mount removed |
| `prepare-audio.sh` (`/odm` patch) | **NO (Obsolete on HyperOS)** | **YES (Removed in Phase 9)** | Unnecessary ODM overlay removed |
| `privapp-permissions-*.xml` | Essential if Google systemized | Yes (In APK-only mode) | Low (XML permissions declaration) |
| LSPosed Scope (System processes only) | Essential for hooks | No | Isolated; zero banking app exposure |

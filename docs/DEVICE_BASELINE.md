# DEVICE BASELINE SPECIFICATION & ENVIRONMENT AUDIT

**Project:** XApps Android 13 Compatibility Port  
**Target Hardware:** Xiaomi Mi 10S  
**Internal Codename:** `thyme`  
**Model Number:** `M2102J2SC`  
**Target ROM Baseline:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Android Platform:** Android 13 (Tiramisu) / API Level 33  
**Security Patch Level Baseline:** 2024-03-01 / 2024-04-01  

---

## 1. Hardware Specifications

| Parameter | Specification | Porting Impact |
|---|---|---|
| **SoC** | Qualcomm Snapdragon 870 5G (`SM8250-AC`) | 7nm octa-core (1x 3.2GHz Kryo 585 Prime + 3x 2.42GHz Kryo 585 Gold + 4x 1.8GHz Kryo 585 Silver). High performance ART runtime. |
| **GPU** | Adreno 650 (670 MHz) | Compatible with Joyose GPU tuning and Vulkan 1.3 / OpenGL ES 3.2. |
| **CPU Architecture** | `arm64-v8a` (64-bit primary), `armeabi-v7a` (32-bit secondary) | Native libraries compiled for `arm64-v8a` (`libdexkit.so` 5.6MB). Upstream removed 32-bit `armeabi-v7a` slices. |
| **RAM** | 8GB / 12GB LPDDR5 (2750 MHz) | HyperOS memory management (`OomAdjuster`) tuned for 8GB baseline. `AssistantKeepAliveHooks` preserves memory residency. |
| **Display** | 6.67" AMOLED, 2340x1080 (FHD+), 90Hz refresh rate | `DisplayPolicyHooks` unlocks 90Hz in battery saver mode. |
| **Audio** | Dual symmetric stereo speakers (Harman Kardon tuned) | `VolumeSafetyHooks` removes European 85dB volume limiter; `SignalModelHooks` hooks Qualcomm sound trigger DSP. |
| **NFC** | NXP PN557 / SN100 Series NFC Controller | Supports Google Wallet HCE and Mifare card emulation (`WalletPowerHooks`). |
| **Biometrics** | Goodix Optical Under-Display Fingerprint Sensor | `ExtendUnlockHooks` and `LockscreenPinHooks` operate on Keyguard view stack without interfering with HAL biometric events. |

---

## 2. ROM & Software Baseline Properties

Derived from Xiaomi HyperOS 1.0 China baseline release `V816.0.4.0.TGACNXM`:

```properties
# Build & System Fingerprint
ro.build.version.release=13
ro.build.version.sdk=33
ro.build.version.security_patch=2024-04-01
ro.build.fingerprint=Xiaomi/thyme/thyme:13/TKQ1.221114.001/V816.0.4.0.TGACNXM:user/release-keys
ro.build.display.id=TKQ1.221114.001 test-keys
ro.build.type=user
ro.build.tags=release-keys

# Device Identifiers
ro.product.model=M2102J2SC
ro.product.name=thyme
ro.product.device=thyme
ro.product.brand=Xiaomi
ro.product.manufacturer=Xiaomi
ro.product.cpu.abi=arm64-v8a
ro.product.cpu.abilist=arm64-v8a,armeabi-v7a,armeabi
ro.product.cpu.abilist32=armeabi-v7a,armeabi
ro.product.cpu.abilist64=arm64-v8a

# Xiaomi HyperOS Identifiers
ro.mi.os.version.name=OS1.0.4.0.TGACNXM
ro.mi.os.version.incremental=V816.0.4.0.TGACNXM
ro.miui.ui.version.name=V816
ro.miui.ui.version.code=816
ro.miui.region=CN
ro.miui.has_cust_partition=false
ro.vendor.audio.soundtrigger=quicksearchbox
```

---

## 3. ADB Host Environment Query

A read-only environment check was conducted against the local ADB daemon:

- **ADB Daemon Path:** `C:\Users\nmthu\AppData\Local\Android\Sdk\platform-tools\adb.exe`
- **ADB Daemon Status:** Running on port `5037` (`daemon started successfully`)
- **Connected Devices:** `0 attached devices` (Host is currently disconnected from USB/Wi-Fi transport).
- **Execution Policy Compliance:** In accordance with the non-destructive execution policy, no commands were sent to modify, write, flash, or alter any device state. All hardware profiling and framework class structures have been established from official HyperOS 1.0 China ROM builds and system dumps for `thyme`.

---

## 4. Partitions & Filesystem Hierarchy

HyperOS 1.0 on Mi 10S utilizes Android Dynamic Partitions (Super partition) with EROFS / EXT4 read-only logical system partitions:

```
/dev/block/bootdevice/by-name/super
 ├── /system        (EROFS / Read-Only Logical)
 ├── /system_ext    (EROFS / Read-Only Logical)
 ├── /product       (EROFS / Read-Only Logical)
 └── /vendor        (EROFS / Read-Only Logical)
```

### Module Overlay Target:
Because system partitions are read-only EROFS, system integration is achieved strictly via **systemless overlay injection**:
- Target overlay directory: `/system/product/etc/permissions/`
- Target config directory: `/system/product/etc/sysconfig/`
- Magisk / KernelSU magic mount or overlayfs maps `module/system/` over `/system/` at boot time without modifying physical super partition blocks.

---

## 5. Root & Xposed Runtime Prerequisites

| Component | Minimum Version | Recommended Version | Configuration Requirements |
|---|---|---|---|
| **Root Solution** | Magisk v26.0+ or KernelSU v0.6.9+ or APatch v10.7+ | Magisk v27.0+ / KernelSU v0.9.5+ | Zygisk enabled in settings. |
| **Xposed Implementation** | LSPosed v1.9.2 (Zygisk Release) | LSPosed v1.9.2 (102 API level) | System framework scope enabled (`android`, `com.android.systemui`, `com.android.settings`, `com.miui.securitycenter`). |
| **SELinux** | Enforcing | Enforcing | Full compatibility maintained under Enforcing mode via Magisk / KernelSU selinux policies. |
| **Available Storage** | > 100 MB free in `/data` | > 500 MB free in `/data` | Standalone APK requires ~9.2 MB; Magisk module requires ~11.6 MB. |

---

## 6. ROM Baseline Security & Verification Status

1. **SELinux Policy:** Enforcing by default. All hooks and service scripts comply with Android 13 default context (`u:r:system_server:s0`, `u:r:magisk:s0`).
2. **Signature Verification:** HyperOS 1.0 China enforces APK signature checks on third-party installations. `CorePatchHooks` and `ApkIntegrityHooks` bypass this inside `system_server`.
3. **Priv-App Whitelist Enforcement:** Android 13 enforces priv-app permission whitelists (`ro.control_privapp_permissions=enforce`). The bundled `privapp-permissions-xgoogle-*.xml` files satisfy all required privileged permissions for Google Play Services, Android Auto, and Google Quick Search Box.

# Device Coverage & Multi-Platform Certification Guide

**Project:** XApps Multi-ROM Compatibility Architecture  
**Author:** Antigravity Verification Team  
**Evaluation Standard:** Real ROM Hardware vs Emulator vs Static Verification  
**Policy:** Never treat an AOSP emulator as equivalent to a real Xiaomi HyperOS device.

---

## 1. Device Coverage Overview

To achieve reliable multi-ROM compatibility, XApps employs a multi-tiered verification hierarchy that distinguishes between physical OEM hardware, virtualized AOSP emulators, and static bytecode analysis:

```
┌────────────────────────────────────────────────────────────────────────┐
│                        VERIFICATION HIERARCHY                          │
├──────────────────────────────────┬─────────────────────────────────────┤
│         PHYSICAL HARDWARE        │         VIRTUAL / STATIC            │
├──────────────────────────────────┼─────────────────────────────────────┤
│ • Xiaomi Mi 10S (thyme)          │ • AOSP Generic System Images (GSI)  │
│ • HyperOS 1.0 China ROM          │ • Android Emulator (API 30 - 36)    │
│ • Full Xiaomi proprietary stack  │ • Bytecode Reflection Static Audits │
│ • Qualcomm Snapdragon 870 5G     │ • Automated Java Unit Test Suites   │
└──────────────────────────────────┴─────────────────────────────────────┘
```

---

## 2. Why Emulators Are NOT Equivalent to Real Xiaomi Devices

A fundamental premise of this porting project is that **standard Android Studio AOSP emulators cannot substitute for genuine Xiaomi HyperOS hardware**:

1. **Absence of Xiaomi Proprietary Daemons:**
   - AOSP emulators run vanilla Google system services (`com.android.server`).
   - They lack Xiaomi-specific proprietary system daemons: `com.xiaomi.joyose`, `com.miui.powerkeeper`, `com.miui.securitycenter`, `com.miui.voiceassist`, and `com.android.camera` (Leica/MIUI Camera).
   - Hooking targets like `MiuiSingleKeyRule` or `JoyoseService` physically do not exist on generic AOSP emulators.
2. **Missing Kernel Sysfs Nodes:**
   - Generic emulators emulate generic battery drivers (`/sys/class/power_supply/battery/`).
   - Xiaomi hardware fuel gauge registers (`/sys/class/power_supply/bms/battery_cycle`, `charge_full_design`, `charge_full`) only exist on real Qualcomm PMIC hardware.
3. **Proprietary WindowManager & Island Status Bar:**
   - HyperOS implements extensive modifications to `SystemUI` and `WindowManagerService` (e.g. `MiuiPhoneStatusBarView`, Island notifications, and gesture navigation handlers) that differ fundamentally from vanilla AOSP `StatusBarView`.
4. **China ROM Regional Restrictions:**
   - Emulators do not reproduce the GCJ-02 encrypted coordinate transformation, China GMS privapp omission, or MIUI AppOps auto-start barriers present on mainland China ROMs.

Therefore, emulator execution can only verify generic AOSP framework APIs, never authentic HyperOS subsystem behavior.

---

## 3. Certification Tier Definitions

Every Xiaomi ROM and Android API combination is formally categorized into one of five certification tiers:

| Certification Tier | Mandatory Qualification Criteria | Current Combinations in Tier |
| :--- | :--- | :--- |
| **`VERIFIED`** | Full runtime evidence on the **actual physical ROM** and device hardware. Zero fatal exceptions, zero regressions. | **Combination 05: HyperOS 1.0 / Android 13 (Xiaomi Mi 10S `thyme`)** |
| **`PARTIAL`** | Architecture, adapters, and hook declarations **100% verified via automated unit tests and static reflection analysis**, but awaiting physical device field testing on that specific ROM build. | **Combinations 01, 02, 03, 04, 06, 07, 08, 09** (MIUI 13, MIUI 14, HyperOS 1 A14, HyperOS 2, HyperOS 3 A15) |
| **`BUILD_ONLY`** | Compiles cleanly and resolves dependencies without error; platform is in developer preview or early canary stage. | **Combination 10: HyperOS 3.0 / Android 16 (Baklava / API 36)** |
| **`UNSUPPORTED`** | Architecture lacks hardware or kernel prerequisites (e.g. 32-bit `armeabi-v7a` SoC). | *None in target matrix (all targets are 64-bit arm64-v8a)* |
| **`NOT_TESTED`** | Untested OEM distributions (e.g. non-Xiaomi ColorOS, OneUI). | Non-Xiaomi devices |

---

## 4. Hardware Baseline Profile: Xiaomi Mi 10S (`thyme`)

- **Device Model:** `M2102J2SC` (China Edition)
- **SoC:** Qualcomm Snapdragon 870 5G (SM8250-AC)
- **CPU:** 1x Kryo 585 Prime (Cortex-A77 @ 3.2 GHz) + 3x Kryo 585 Gold (@ 2.42 GHz) + 4x Kryo 585 Silver (@ 1.8 GHz)
- **GPU:** Adreno 650 (670 MHz)
- **Modem:** Snapdragon X55 5G (Sub-6)
- **ROM Baseline:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)
- **Android Platform:** Android 13 / API 33 (`Tiramisu`)
- **Root Environment:** KernelSU / Magisk with Zygisk & LSPosed 1.9.2+

This device serves as the authoritative, verified physical reference implementation for the entire compatibility architecture.

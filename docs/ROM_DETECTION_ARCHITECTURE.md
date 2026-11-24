# Multi-ROM Detection Architecture & Platform Resolution

**Project:** XApps Multi-ROM Compatibility Architecture  
**Author:** Antigravity Architecture Team  
**Package:** `io.github.leekin2.xapps.common.compat`  
**Core Class:** [`RomDetection.java`](file:///c:/Users/nmthu/Downloads/XAppsFork/common/src/main/java/io/github/leekin2/xapps/common/compat/RomDetection.java)

---

## 1. Architectural Philosophy

Traditional Xposed and root modules often rely on hardcoded SDK integers (`Build.VERSION.SDK_INT == 33`) or static class lookups. On heavily customized vendor distributions like Xiaomi HyperOS and MIUI, this approach introduces severe fragility:
1. Two devices running the same Android API (e.g. API 33) may run fundamentally different OEM framework generations (MIUI 14 vs. HyperOS 1.0).
2. Two devices running the same HyperOS generation (e.g. HyperOS 3.0) may run completely different underlying Android versions (Android 15 / API 35 vs. Android 16 / API 36).
3. Vendor classes and single-key policy handlers relocate between Android framework releases (e.g., `com.android.server.policy` -> `com.android.server.input.shortcut`).

To solve this, XApps implements a **Two-Tier Detection Hierarchy**:
- **Tier 1 (ROM Family Identification):** Inspects vendor system properties to determine the OEM generation (`MIUI_13`, `MIUI_14`, `HYPER_OS_1`, `HYPER_OS_2`, `HYPER_OS_3`).
- **Tier 2 (Underlying API & Capability Validation):** Queries `Build.VERSION.SDK_INT` and dynamic framework reflection to ensure the active Android base supports required system services.

---

## 2. Detection Flow & Heuristics

```
                       ┌─────────────────────────┐
                       │  Device Boot / Zygote   │
                       └────────────┬────────────┘
                                    │
                    Query "ro.mi.os.version.name"
                                    │
          ┌─────────────────────────┴─────────────────────────┐
          │ Has HyperOS Property?                              │
          ▼ YES                                                ▼ NO
┌───────────────────────┐                    Query "ro.miui.ui.version.name"
│ • Starts with "OS3."? │                                      │
│   -> HYPER_OS_3       │                    ┌─────────────────┴─────────────────┐
│ • Starts with "OS2."? │                    │ Has MIUI Property?                │
│   -> HYPER_OS_2       │                    ▼ YES                               ▼ NO
│ • Starts with "OS1."? │          ┌───────────────────┐               ┌───────────────────┐
│   -> HYPER_OS_1       │          │ • "V140" -> MIUI14│               │ Xiaomi Hardware?  │
└───────────────────────┘          │ • "V130" -> MIUI13│               └─────────┬─────────┘
                                   └───────────────────┘                         │
                                                                       ┌─────────┴─────────┐
                                                                       ▼ YES               ▼ NO
                                                             Fallback to API:     GENERIC_AOSP
                                                             • API >= 35: HYPER2
                                                             • API >= 33: HYPER1
                                                             • API >= 31: MIUI14
                                                             • API <= 30: MIUI13
```

---

## 3. System Properties Reference

The following table details the authoritative Android and Xiaomi vendor system properties queried by `RomDetection.java`:

| Property Key | Source Subsystem | Example Value | Interpretation |
| :--- | :--- | :--- | :--- |
| `ro.mi.os.version.name` | Xiaomi HyperOS Init | `OS1.0.4.0.TGACNXM` | Identifies HyperOS 1.0; prefixes `OS2.` and `OS3.` identify HyperOS 2.0 & 3.0. |
| `ro.mi.os.version.code` | Xiaomi HyperOS Init | `1`, `2`, `3` | Integer code for major HyperOS release. |
| `ro.miui.ui.version.name` | Legacy MIUI Init | `V140`, `V130` | Identifies MIUI 14 and MIUI 13. |
| `ro.miui.ui.version.code` | Legacy MIUI Init | `14`, `13` | Integer code for major MIUI release. |
| `ro.build.version.incremental` | AOSP Build Prop | `V816.0.4.0.TGACNXM` | HyperOS 1.0 build baseline begins with `V816.`; MIUI 14 begins with `V14.`. |
| `ro.build.version.sdk` | AOSP Framework | `33`, `34`, `35`, `36` | Underlying Android platform API level. |
| `ro.product.device` | AOSP Hardware | `thyme`, `fuxi`, `ishtar` | Hardware codename for device-specific sysfs tuning. |
| `ro.miui.region` | Xiaomi Regionalizer | `CN`, `GLOBAL`, `EEA`, `IN` | Distinguishes mainland China builds from international global branches. |

---

## 4. Regional Branch Adaptation

Xiaomi ROMs operate across two major branch categories with distinct permission models:
1. **China Mainland Builds (`CN`):**
   - Omit Google Mobile Services (GMS) priv-app allowlists from `/product/etc/permissions/`.
   - Feature proprietary XiaoAI voice assistance as the default system assistant.
   - Enforce GCJ-02 encrypted coordinate offsets on location data.
   - Restrict background autostart and network activity via MIUI AppOps.
2. **Global / International Builds (`GLOBAL`, `EEA`, `IN`, `RU`, `ID`, `TR`, `TW`):**
   - Include complete GMS priv-app allowlists and Google SetupWizard.
   - Default to Google Assistant and native WGS-84 location coordinates.

`RomDetection.isChinaRom()` dynamically detects regional builds and activates China-specific compensations (such as GMS permission injection, GCJ-02 to WGS-84 coordinate transformation, and XiaoAI key redirection) only where required.

---

## 5. Performance & Safety Design

- **Thread-Safe Caching:** All property lookups are cached in `volatile` fields upon first query, ensuring zero performance penalty during high-frequency method invocations.
- **Reflection Protection:** `SystemProperties.get` is invoked via safe reflection; failures return sensible fallback defaults without throwing exceptions.
- **Test Overrides:** Provides `RomDetection.setCachedFamilyForTesting(RomFamily)` to allow deterministic unit testing of all ROM branches on any host environment.

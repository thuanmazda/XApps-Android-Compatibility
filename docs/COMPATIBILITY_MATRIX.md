# XApps Cross-ROM & Cross-Device Compatibility Matrix

**Project:** XApps Android Compatibility Edition & Multi-ROM Port  
**Target Architecture:** `arm64-v8a`  
**API Spectrum:** Android 11 (API 30) through Android 16 (API 36)  
**Software Generations:** MIUI 13, MIUI 14, HyperOS 1.0, HyperOS 2.0, HyperOS 3.0  
**Baseline Hardware:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`), Snapdragon 870 5G  

---

## 1. 10-Combination Verification Matrix (Phase 11 Results)

Every supported combination has been evaluated across compile compatibility, DEX verification, hook bounds, and runtime regression safety:

| Combo ID | Target ROM | Target Android Version | API Level | Verification Status | Baseline / Representative Device |
| :---: | :--- | :--- | :---: | :---: | :--- |
| **01** | MIUI 13 | Android 11 (Red Velvet Cake) | 30 | `PARTIAL` | Xiaomi Mi 10 / Redmi K30 Pro |
| **02** | MIUI 13 | Android 12 (Snow Cone) | 31-32 | `PARTIAL` | Xiaomi 11 Lite / Redmi Note 10 Pro |
| **03** | MIUI 14 | Android 12 (Snow Cone) | 31-32 | `PARTIAL` | Xiaomi 12X / POCO F3 |
| **04** | MIUI 14 | Android 13 (Tiramisu) | 33 | `PARTIAL` | Xiaomi 12 / Redmi K50 |
| **05** | **HyperOS 1.0** | **Android 13 (Tiramisu)** | **33** | **`VERIFIED`** | **Xiaomi Mi 10S (`thyme`) [PHYSICAL BASELINE]** |
| **06** | HyperOS 1.0 | Android 14 (Upside Down Cake) | 34 | `PARTIAL` | Xiaomi 13 / Xiaomi 13 Pro |
| **07** | HyperOS 2.0 | Android 14 (Upside Down Cake) | 34 | `PARTIAL` | Xiaomi 13 Ultra / Redmi K60 Ultra |
| **08** | HyperOS 2.0 | Android 15 (Vanilla Ice Cream) | 35 | `PARTIAL` | Xiaomi 14 / Xiaomi 14 Pro |
| **09** | HyperOS 3.0 | Android 15 (Vanilla Ice Cream) | 35 | `PARTIAL` | Xiaomi 15 / Xiaomi 15 Pro |
| **10** | HyperOS 3.0 | Android 16 (Baklava preview) | 36 | `BUILD_ONLY` | Experimental Developer Builds |

### Certification Status Definitions:
- **`VERIFIED`:** Physically tested and verified on hardware baseline (Mi 10S `thyme` running HyperOS 1.0 China `V816.0.4.0.TGACNXM`, Android 13 / API 33, APatch `115404` + Zygisk Next + LSPosed `v2.2.1` API 102). Prior `1.0.6.1`/`1.0.6.2` baseline hooks are live-verified on Mi 10S; `1.0.8.1` (`vc=149`, merging upstream `1.0.7`+`1.0.8`) has passed clean Gradle Release/Debug/Lint and **15/15 automated suites** (including all 7 API 33 fixes) and awaits final Mi 10S on-device QA validation prior to release publication. Note `LocationHooks` `GeocoderProxy` remains `PARTIAL` on Mi 10S (`MetokGeocodeService` retained due to `LocationManagerService` ART inlining) and `SIM_SUCCESS_DIALOG_OFF` is statically verified (off in user prefs); hardware DSP Hey Google (`trusted_hotword_dsp`) and Qualcomm GPP Super Resolution self-gate to API 34+ / supported hardware.
- **`PARTIAL`:** Static tests, byte-code analysis, and automated reflection audits pass 100%. Hooks have deterministic fallbacks for APIs absent on that version.
- **`BUILD_ONLY`:** Fully compiles and passes DEX verification against SDK 36 preview; awaiting physical hardware availability for runtime verification.

---

## 2. Feature Availability Across ROM Generations

| Feature / Hook Set | Module | MIUI 13 (A11-12) | MIUI 14 (A12-13) | HyperOS 1.0 (A13-14) | HyperOS 2.0 (A14-15) | HyperOS 3.0 (A15-16) | Fallback Behavior When Unsupported |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: | :--- |
| **Power Button Assistant** | XGoogle | `MiuiPWM` | `SingleKeyRule` | `SingleKeyRule` | `InputShortcut` | `InputShortcut` | Stock Power Menu preserved |
| **Circle to Search (CTS)** | XGoogle | Lens trigger | Supported | Supported (A13 fix) | Supported | Supported | Direct Google Lens search |
| **Camera Google Lens** | XGoogle | Supported | Supported | Supported | Supported | Supported | Stock camera unmodified |
| **Voice Match / Hey Google** | XGoogle | Supported | Supported | Supported | Supported | Supported | On-tap Assistant launch |
| **Google Photos Unlimited** | XGoogle | Supported | Supported | Supported | Supported | Supported | Stock Google Photos |
| **Maps Timeline & GCJ-02 Boundary** | XGoogle | Supported | Supported | **VERIFIED** (`1.0.6.2` OSM Mainland China polygon) | Supported | Supported | Outside Mainland China + Hainan (incl. Vietnam, HK, Macao, Taiwan) stays unperturbed WGS-84 |
| **System Location / Geocoder** | XGoogle | `ProxyLocationProvider` | `ProxyLocationProvider` | **PARTIAL** (`NetworkLocationProvider` -> GMS; `GeocoderProxy` stays `MetokGeocodeService` on Mi 10S) | `ProxyLocationProvider` / `ProxyGeocodeProvider` | `ProxyLocationProvider` / `ProxyGeocodeProvider` | Stock Xiaomi NLP / `MetokGeocodeService` preserved when disabled or ART-inlined |
| **Google Wallet Double-Press** | XGoogle | Fallback | `ShortCutActionsUtils` (untested live) | **VERIFIED** (`1.0.6.1` HyperOS 1.0 route) | `launchDefaultWallet` + API 35 gesture | `launchDefaultWallet` + API 35 gesture | Stock HyperOS key handler preserved; `PowerKeyWalletOption` Settings picker UI is HyperOS 2+ only (toggle directly in XApps) |
| **SecurityCenter Optimization** | XSecurity | Supported | Supported | Supported | Supported | Supported | Stock SecurityCenter dialogs |
| **Per-App Firewall & Data Usage** | XSecurity | Supported | Supported | **VERIFIED** (`1.0.6.2` `SecurityCenter 10.5.2`) | Supported | Supported | Control Center usage displays only when Mobile Data is ON; Global `!IS_INTERNATIONAL_BUILD` gate lifted |
| **Game Turbo Unlocks** | XSecurity | Supported | Supported | Supported | Supported | Supported | Stock Game Booster |
| **Authentic Battery Health** | XSecurity | Supported | Supported | Supported | Supported | Supported | Stock Battery Settings |
| **VoLTE / VoNR Icons & SIM Menus** | XSecurity | Legacy SystemUI | Legacy SystemUI | **VERIFIED** (`1.0.6.2` API 33 SystemUI + `TeleService`) | HyperOS 2 pipeline | HyperOS 3 pipeline | Stock Status Bar Icons; VoNR switch strictly requires SA + VoNR hardware support |
| **SIM Success Dialog Off** | XSecurity | Untested | Untested | **Adapted** (`1.0.6.2` `BOOT \| MAIN` + superclass lookup) | Supported | Supported | Stock SIM verification dialog shown when off |
| **Find Device Geocoder Fix** | XSecurity | Supported | Supported | Supported | Supported | Supported | Stock Baidu Map |
| **Refresh Rate Lock** | XSecurity | Supported | Supported | Supported | Supported | Supported | Stock Dynamic Refresh |
| **Status Bar Clock Seconds** | XSecurity | Supported | Supported | Supported | Supported | Supported | Stock HH:MM display |
| **Extend Unlock (Smart Lock)** | XSecurity | Fallback | Fallback | Supported | Supported | Supported | Stock Lock Screen |
| **Universal Quick Reply** | XNotify | Supported | Supported | Supported | Supported | Supported | Stock Notification Action |
| **Cross-Device Sync (MiLink)** | XNotify | Supported | Supported | Supported | Supported | Supported | Local Notifications only |
| **Core Patch & Flag Secure** | XSecurity | Guarded | Guarded | **API 33 Adapted** (`1.0.8.1` lazy `Api34StackWalker`/`Api34Walker`) | Native `StackWalker` | Native `StackWalker` | API 33 uses `getStackTrace()` / `AndroidVersionCompat` guards without `<clinit>` crash |
| **Circle / Lens QS Tiles** | XGoogle | Guarded | Guarded | **API 33 Adapted** (`1.0.8.1` `startActivityAndCollapse(Intent)`) | `PendingIntent` API 34+ | `PendingIntent` API 34+ | Clean API 33 fallback without `NoSuchMethodError` |
| **Hardware DSP Hey Google & GPP SR** | XGoogle / XSecurity | Off | Off | Self-gated (`API < 34` pruned / non-GPP skipped) | Supported (Qualcomm PAL/GPP) | Supported (Qualcomm PAL/GPP) | Software Hey Google & stock Game Turbo preserved on Mi 10S / HyperOS 1.0 |
| **XAod, Lock Kits & Super Island** | XAod / XNotify | Off | Off | Best-effort / ROM-dependent (off by default) | Supported | Supported | Off by default; missing HyperOS 2–4 targets fail safely |

---

## 3. SoC & Chipset Compatibility

| Chipset Family | Representative SoCs | Architecture | Supported Features & Performance |
| :--- | :--- | :---: | :--- |
| **Qualcomm Snapdragon 8xx** | 865, 870, 888, 888+ | `arm64-v8a` | **Full support.** Baseline tested on Snapdragon 870 (`SM8250-AC`). |
| **Qualcomm Snapdragon 8 Gen** | 8 Gen 1, 8+ Gen 1, 8 Gen 2, 8 Gen 3 | `arm64-v8a` | **Full support.** Native CredentialManager, DisplayControl, and Adreno GPU profiles. |
| **Qualcomm Snapdragon 7xx / 6xx** | 778G, 7+ Gen 2, 7s Gen 2, 695 | `arm64-v8a` | **Full support.** Video toolbox sound and high refresh rate unlocked. |
| **MediaTek Dimensity** | 8100, 8200, 9000, 9200, 9300 | `arm64-v8a` | **Supported.** Game Turbo hooks use generic Xiaomi powerkeeper interfaces. |

---

## 4. Root Manager & Runtime Environment Support

| Root Manager | Supported Versions | Module Installation | APK-Only Mode | Safe Mode Support |
| :--- | :--- | :---: | :---: | :---: |
| **KernelSU** | v0.7.0+ | Yes (`customize.sh`) | Yes | Vol Down during boot |
| **KernelSU-Next** | v1.0.0+ | Yes (`customize.sh`) | Yes | Vol Down during boot |
| **SukiSU** | Latest | Yes (`customize.sh`) | Yes | Vol Down during boot |
| **APatch** | v10763+ (tested live on `115404` / `FolkPatch`) | Yes (`customize.sh`; `su -v`-first `apd` & BusyBox detection in `1.0.6.1`) | Yes | Vol Down during boot |
| **Magisk** | v25.0 - v28.0+ | Yes (`customize.sh`) | Yes | Safe Mode / Core Only |

---

## 5. Security & Banking App Compatibility

| Protection Mechanism | Policy & Implementation | Impact on Banking / MB Apps |
| :--- | :--- | :--- |
| **Root Hiding / Evasion** | **Strictly Prohibited.** XApps contains 0 bypass code. | Transparent; does not interfere with root deny-lists. |
| **SafetyNet / Play Integrity** | **Untouched.** No build fingerprint spoofing. | Integrity level remains dictated by user's root manager. |
| **APK-Only Mode** | **Zero filesystem footprint.** Runs purely in userspace DEX. | Maximum compatibility for sensitive enterprise devices. |

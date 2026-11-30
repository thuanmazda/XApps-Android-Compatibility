# Release Artifact Manifest: XApps v1.0.6-thyme-a13.1 (`1.0.6.1`)

**Project:** XApps Android Compatibility Edition (Multi-ROM Port)  
**Original Creator & Upstream Development:** [@Leekin2](https://github.com/Leekin2) ([Leekin2/XApps](https://github.com/Leekin2/XApps))  
**Android 13 Port, Hotfix Implementation & Modifications:** [@thuanmazda](https://github.com/thuanmazda)  
**Version Tag:** `v1.0.6-thyme-a13.1`  
**Version Metadata:** `versionName=1.0.6.1` | `versionCode=147` | `applicationId=io.github.leekin2.xapps` | `module id=xapps`  
**Release Name:** `XApps — XGoogle Wallet Hotfix`  
**Target Baseline:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`) on HyperOS 1.0 China ROM (`V816.0.4.0.TGACNXM`), Android 13 (API 33)  
**Multi-ROM Platform Scope:** MIUI 13 through HyperOS 3.0 (Android 11 to 16 / API 30 to 36)  
**Date of Release:** November 30, 2026  
**License:** GNU Affero General Public License v3.0 (AGPL-3.0)

---

## 1. GitHub Repository Publication Metadata

| Metadata Field | Value |
| :--- | :--- |
| **Repository** | `https://github.com/thuanmazda/XApps-Android-Compatibility` |
| **Description** | Android compatibility port of XApps for MIUI 13/14 and HyperOS 1/2/3, maintained by @thuanmazda. |
| **Active Branch** | `android13-port` |
| **Upstream Reference** | `https://github.com/Leekin2/XApps` (`v1.0.6`, commit `e68b002`) |
| **Release Tag** | `v1.0.6-thyme-a13.1` |
| **Release Title** | `XApps — XGoogle Wallet Hotfix` |

---

## 2. Release Binaries & Cryptographic Checksums

All official release artifacts have been built cleanly, validated via `aapt2` / `apksigner` / `tests/run_automated_tests.py` (14/14 PASS), and cataloged:

| Binary Artifact | Format | Exact Size | SHA-256 Cryptographic Checksum | Target Use Case |
| :--- | :---: | :---: | :--- | :--- |
| **`XApps-1.0.6.1-thyme-a13.apk`** | Android Package | 9,085,880 B | `276CE02122B22B1D701913C0483B8936FDF0FFC81272364F1BA45EB86A4994B6` | Production Release APK (R8-minified, `minSdk 33`, `targetSdk 36`, `arm64-v8a`, `versionCode=147`) for APK-Only Mode or in-place upgrade. |
| **`XApps-1.0.6.1-thyme-a13.zip`** | Root Module ZIP | 11,333,889 B | `348EE7916E25F2D0660A13E4D82571EF066199A0D0EC839C761A6509DF6D9E0F` | Flashable Multi-ROM Root Companion Module (`id=xapps`, `version=1.0.6.1`, `versionCode=147`) for APatch, KernelSU, KernelSU-Next, SukiSU, and Magisk. |
| **`XApps-1.0.6.1-thyme-a13-debug.apk`** | Android Package | 76,348,336 B | `7A188E86490DE0569836968E713D5B80E1E116F0FAA37353B037D2C9C3488C51` | Diagnostic Debug APK with unstripped symbols and `android:debuggable=true` for troubleshooting. |
| **`SHA256SUMS.txt`** | Plain Text | 288 B | `438450F7EB05A54975240C6B74788BD5F5AF7E11A8C96C27526BC78AC71672AC` | Standard SHA-256 verification manifest. |

Verification command:
```bash
sha256sum -c SHA256SUMS.txt
```

---

## 3. Package Structure & Internal Layout

### 3.1 Release APK Layout (`XApps-1.0.6.1-thyme-a13.apk`)
```text
XApps-1.0.6.1-thyme-a13.apk
├── AndroidManifest.xml          (package=io.github.leekin2.xapps, versionCode=147, versionName=1.0.6.1, minSdk=33, targetSdk=36, compileSdk=37, debuggable=absent)
├── classes.dex                  (R8-minified XApps UI, XGoogle/XSecurity/XNotify hooks, WalletPowerPolicy & HyperOS 1.0 Wallet hooks)
├── META-INF/xposed/
│   ├── module.prop              (minApiVersion=102, targetApiVersion=102, exceptionMode=protective)
│   └── java_init.list           (io.github.leekin2.xapps.XAppsModule)
├── lib/arm64-v8a/
│   ├── libdexkit.so             (Native DexKit pattern search engine)
│   └── libandroidx.graphics.path.so
├── res/                         (Shrunk resources, Compose/Miuix assets, localized strings)
└── assets/
    └── xapps-module.zip         (4,722,901 B, 35 entries synced with module/, version=1.0.6.1, versionCode=147)
```

### 3.2 Root Module Layout (`XApps-1.0.6.1-thyme-a13.zip`)
```text
XApps-1.0.6.1-thyme-a13.zip
├── customize.sh                 (API >= 33 gate, HyperOS minimization & pruning)
├── boot-completed.sh            (SDK >= 34 role guard, boot key/permission setup)
├── status.sh                    (su -v APatch-first BusyBox diagnostics)
├── uninstall.sh                 (Non-destructive rollback of double_click_power_key & key backups)
├── module.prop                  (id=xapps, name=XApps, version=1.0.6.1, versionCode=147, author=Leekin)
├── xapps.apk                    (Byte-identical copy of XApps-1.0.6.1-thyme-a13.apk)
├── META-INF/com/google/android/
│   ├── update-binary
│   └── updater-script
├── calendar/                    (GoogleCalendarSyncAdapter.apk, sync-setup.dex)
└── system/product/              (Privapp permissions, sysconfigs, AndroidAutoStub, hotword components)
```

---

## 4. Documentation Artifacts Accompanying Release

- [`README.md`](../README.md): Project overview, dual installation modes, LSPosed scope table, Wallet compatibility notes, and verified checksums.
- [`CHANGELOG.md`](../CHANGELOG.md): Full changelog from upstream `1.0` through `1.0.6.1-thyme-a13` (`v1.0.6-thyme-a13.1`).
- [`CREDITS.md`](../CREDITS.md), [`NOTICE`](../NOTICE), [`LICENSE`](../LICENSE): Full dual attribution (`@Leekin2` & `@thuanmazda`) and AGPL-3.0 copyleft compliance.
- [`docs/RELEASE_NOTES.md`](RELEASE_NOTES.md): Hotfix release notes, tested compatibility, checksums, and upgrade/rollback instructions.
- [`docs/XGOOGLE_FEATURE_MATRIX.md`](XGOOGLE_FEATURE_MATRIX.md), [`docs/COMPATIBILITY_MATRIX.md`](COMPATIBILITY_MATRIX.md), [`docs/KNOWN_LIMITATIONS.md`](KNOWN_LIMITATIONS.md), [`docs/INSTALLATION_GUIDE.md`](INSTALLATION_GUIDE.md): Updated feature, compatibility, limitation, and installation documentation.
- Phase 14–19 Hotfix Engineering Reports: [`PHASE_14_ROOT_CAUSE_REPORT.md`](PHASE_14_ROOT_CAUSE_REPORT.md), [`PHASE_15_HOOK_CONFIGURATION_REPORT.md`](PHASE_15_HOOK_CONFIGURATION_REPORT.md), [`PHASE_16_IMPLEMENTATION_REPORT.md`](PHASE_16_IMPLEMENTATION_REPORT.md), [`PHASE_17_QA_REPORT.md`](PHASE_17_QA_REPORT.md), [`PHASE_18_BUILD_REPORT.md`](PHASE_18_BUILD_REPORT.md), [`PHASE_19_DOCUMENTATION_REPORT.md`](PHASE_19_DOCUMENTATION_REPORT.md).

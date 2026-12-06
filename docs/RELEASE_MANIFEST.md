# Release Artifact Manifest: XApps v1.0.6-thyme-a13.2 (`1.0.6.2`)

**Project:** XApps Android Compatibility Edition (Multi-ROM Port)  
**Original Creator & Upstream Development:** [@Leekin2](https://github.com/Leekin2) ([Leekin2/XApps](https://github.com/Leekin2/XApps))  
**Android 13 Port, Hotfix Implementation & Modifications:** [@thuanmazda](https://github.com/thuanmazda)  
**Version Tag:** `v1.0.6-thyme-a13.2`  
**Version Metadata:** `versionName=1.0.6.2` | `versionCode=148` | `applicationId=io.github.leekin2.xapps` | `module id=xapps`  
**Release Name:** `XApps — XSecurity Network & Google Maps Location Hotfix`  
**Target Baseline:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`) on HyperOS 1.0 China ROM (`V816.0.4.0.TGACNXM`), Android 13 (API 33)  
**Multi-ROM Platform Scope:** MIUI 13 through HyperOS 3.0 (Android 11 to 16 / API 30 to 36)  
**Date of Release:** December 6, 2026  
**License:** GNU Affero General Public License v3.0 (AGPL-3.0)

---

## 1. GitHub Repository Publication Metadata

| Metadata Field | Value |
| :--- | :--- |
| **Repository** | `https://github.com/thuanmazda/XApps-Android-Compatibility` |
| **Description** | Android compatibility port of XApps for MIUI 13/14 and HyperOS 1/2/3, maintained by @thuanmazda. |
| **Active Branch** | `android13-port` |
| **Upstream Reference** | `https://github.com/Leekin2/XApps` (`v1.0.6`, commit `e68b002`) |
| **Release Tag** | `v1.0.6-thyme-a13.2` |
| **Release Title** | `XApps — XSecurity Network & Google Maps Location Hotfix` |

---

## 2. Release Binaries & Cryptographic Checksums

All official release artifacts have been built cleanly, validated via `aapt2` / `apksigner` / `tests/run_automated_tests.py` (14/14 PASS in both full and `--skip-packaged` modes), and cataloged:

| Binary Artifact | Format | Exact Size | SHA-256 Cryptographic Checksum | Target Use Case |
| :--- | :---: | :---: | :--- | :--- |
| **`XApps-1.0.6.2-thyme-a13.apk`** | Android Package | 9,135,036 B | `BB0F5DFB87FB52A71F512D0D1DC6FE38DA0DD2EA89898D32391F5E793F7D4CBB` | Production Release APK (R8-minified, `minSdk 33`, `targetSdk 36`, `arm64-v8a`, `versionCode=148`) for APK-Only Mode or in-place upgrade. |
| **`XApps-1.0.6.2-thyme-a13.zip`** | Root Module ZIP | 11,357,071 B | `47A641E54CB163B4EC4E195C7D4443DF45267D77808707E98BFA34D38A1E8018` | Flashable Multi-ROM Root Companion Module (`id=xapps`, `version=1.0.6.2`, `versionCode=148`) for APatch, KernelSU, KernelSU-Next, SukiSU, and Magisk. |
| **`XApps-1.0.6.2-thyme-a13-debug.apk`** | Android Package | 76,413,880 B | `D61492FFACE6814A349A92A48AE3F46D69DAB75F874A374AAF37583C2350147A` | Diagnostic Debug APK with unstripped symbols and `android:debuggable=true` for troubleshooting. |
| **`SHA256SUMS.txt`** | Plain Text | 288 B | `AA31CACE87BAEFA17416EAC08816D02C1154796E0875AE7D7A9BE704380ECDA7` | Standard SHA-256 verification manifest. |

Verification command:
```bash
sha256sum -c SHA256SUMS.txt
```

---

## 3. Package Structure & Internal Layout

### 3.1 Release APK Layout (`XApps-1.0.6.2-thyme-a13.apk`)
```text
XApps-1.0.6.2-thyme-a13.apk
├── AndroidManifest.xml          (package=io.github.leekin2.xapps, versionCode=148, versionName=1.0.6.2, minSdk=33, targetSdk=36, compileSdk=37, debuggable=absent)
├── classes.dex                  (R8-minified XApps UI, XGoogle/XSecurity/XNotify hooks, WalletPowerPolicy, WgsRegions/Gcj02, NetworkHookPolicy & API 33 hooks)
├── META-INF/xposed/
│   ├── module.prop              (minApiVersion=102, targetApiVersion=102, exceptionMode=protective)
│   └── java_init.list           (io.github.leekin2.xapps.XAppsModule)
├── lib/arm64-v8a/
│   ├── libdexkit.so             (Native DexKit pattern search engine)
│   └── libandroidx.graphics.path.so
├── res/                         (Shrunk resources, Compose/Miuix assets, localized strings)
└── assets/
    └── xapps-module.zip         (4,722,902 B, 35 entries synced with module/, version=1.0.6.2, versionCode=148)
```

### 3.2 Root Module Layout (`XApps-1.0.6.2-thyme-a13.zip`)
```text
XApps-1.0.6.2-thyme-a13.zip
├── customize.sh                 (API >= 33 gate, HyperOS minimization & pruning)
├── boot-completed.sh            (SDK >= 34 role guard, boot key/permission setup)
├── status.sh                    (su -v APatch-first BusyBox diagnostics)
├── uninstall.sh                 (Non-destructive rollback of double_click_power_key & key backups)
├── module.prop                  (id=xapps, name=XApps, version=1.0.6.2, versionCode=148, author=Leekin)
├── xapps.apk                    (Byte-identical copy of XApps-1.0.6.2-thyme-a13.apk)
├── META-INF/com/google/android/
│   ├── update-binary
│   └── updater-script
├── calendar/                    (GoogleCalendarSyncAdapter.apk, sync-setup.dex)
└── system/product/              (Privapp permissions, sysconfigs, AndroidAutoStub, hotword components)
```

---

## 4. Documentation Artifacts Accompanying Release

- [`README.md`](../README.md): Project overview, dual installation modes, LSPosed scope table, Wallet/VoLTE/Maps compatibility notes, and verified checksums.
- [`CHANGELOG.md`](../CHANGELOG.md): Full changelog from upstream `1.0` through `1.0.6.2-thyme-a13` (`v1.0.6-thyme-a13.2`).
- [`CREDITS.md`](../CREDITS.md), [`NOTICE`](../NOTICE), [`LICENSE`](../LICENSE): Full dual attribution (`@Leekin2` & `@thuanmazda`), OSM ODbL 1.0 boundary notice, and AGPL-3.0 copyleft compliance.
- [`docs/RELEASE_NOTES.md`](RELEASE_NOTES.md): Hotfix release notes, tested compatibility, checksums, and upgrade/rollback instructions.
- [`docs/XSECURITY_FEATURE_MATRIX.md`](XSECURITY_FEATURE_MATRIX.md), [`docs/XGOOGLE_FEATURE_MATRIX.md`](XGOOGLE_FEATURE_MATRIX.md), [`docs/COMPATIBILITY_MATRIX.md`](COMPATIBILITY_MATRIX.md), [`docs/KNOWN_LIMITATIONS.md`](KNOWN_LIMITATIONS.md), [`docs/INSTALLATION_GUIDE.md`](INSTALLATION_GUIDE.md): Updated feature, compatibility, limitation, and installation documentation.
- [`docs/FINAL_XSECURITY_NET_MAPS_HOTFIX_REPORT.md`](FINAL_XSECURITY_NET_MAPS_HOTFIX_REPORT.md): Comprehensive engineering report for `v1.0.6-thyme-a13.2` (`1.0.6.2`).

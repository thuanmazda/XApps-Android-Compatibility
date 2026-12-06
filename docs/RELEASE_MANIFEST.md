# Release Artifact Manifest: XApps v1.0.8.1-thyme-a13 (`1.0.8.1`)

**Project:** XApps Android Compatibility Edition (Multi-ROM Port)
**Original Creator & Upstream Development:** [@Leekin2](https://github.com/Leekin2) ([Leekin2/XApps](https://github.com/Leekin2/XApps))
**Android 13 Port, Merge & Compatibility Modifications:** [@thuanmazda](https://github.com/thuanmazda)
**Version Tag:** `v1.0.8.1-thyme-a13`
**Version Metadata:** `versionName=1.0.8.1` | `versionCode=149` | `applicationId=io.github.leekin2.xapps` | `module id=xapps`
**Release Name:** `XApps 1.0.8.1 — Upstream 1.0.7/1.0.8 Merge & Android 13 Port`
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
| **Upstream Reference** | `https://github.com/Leekin2/XApps` (`1.0.8`, commit `3a965b8`) |
| **Release Tag** | `v1.0.8.1-thyme-a13` |
| **Release Title** | `XApps 1.0.8.1 — Upstream 1.0.7/1.0.8 Merge & Android 13 Port` |

---

## 2. Release Binaries & Cryptographic Checksums

All official release artifacts have been built cleanly (`:app:assembleMi10sAndroid13Release`, `:app:assembleMi10sAndroid13Debug`, `:app:lintVitalMi10sAndroid13Release`) and validated via `tests/run_automated_tests.py` (**15/15 PASS** in both full and `--skip-packaged` modes):

| Binary Artifact | Format | Exact Size | SHA-256 Cryptographic Checksum | Target Use Case |
| :--- | :---: | :---: | :--- | :--- |
| **`XApps-1.0.8.1-thyme-a13.apk`** | Android Package | 9,530,636 B | `E671B462287A4E8A34B808C115A158CB4897CFB1E8EC1A02CD6D163E3740E6B2` | Production Release APK (R8-minified, `minSdk 33`, `targetSdk 36`, `arm64-v8a`, `versionCode=149`) for APK-Only Mode or in-place upgrade. |
| **`XApps-1.0.8.1-thyme-a13.zip`** | Root Module ZIP | 11,567,159 B | `AE75CDEEBA4170A35A3CDE80C1AD7A0BE13B958C8562A3278314CC453FF6A299` | Flashable Multi-ROM Root Companion Module (`id=xapps`, `version=1.0.8.1`, `versionCode=149`) for APatch, KernelSU, KernelSU-Next, SukiSU, and Magisk. |
| **`XApps-1.0.8.1-thyme-a13-debug.apk`** | Android Package | 77,235,811 B | `5AFBEEEB74E4F68B9EBF04E14487F4784B99E19BA439DB4F05FC45FFB654AEBA` | Diagnostic Debug APK with unstripped symbols and `android:debuggable=true` for troubleshooting. |
| **`SHA256SUMS.txt`** | Plain Text | 288 B | Verified via `sha256sum -c SHA256SUMS.txt` | Standard SHA-256 verification manifest. |

Verification command:
```bash
sha256sum -c SHA256SUMS.txt
```

---

## 3. Package Structure & Internal Layout

### 3.1 Release APK Layout (`XApps-1.0.8.1-thyme-a13.apk`)
```text
XApps-1.0.8.1-thyme-a13.apk
├── AndroidManifest.xml          (package=io.github.leekin2.xapps, versionCode=149, versionName=1.0.8.1, minSdk=33, targetSdk=36, compileSdk=37, debuggable=absent)
├── classes.dex                  (R8-minified XApps UI, XGoogle/XSecurity/XAod/XNotify hooks, API 33 lazy StackWalker & Tile guards, WalletPowerPolicy, WgsRegions/Gcj02, NetworkHookPolicy)
├── META-INF/xposed/
│   ├── module.prop              (minApiVersion=102, targetApiVersion=102, exceptionMode=protective)
│   └── java_init.list           (io.github.leekin2.xapps.XAppsModule)
├── lib/arm64-v8a/
│   ├── libdexkit.so             (Native DexKit pattern search engine)
│   └── libandroidx.graphics.path.so
├── res/                         (Shrunk resources, Compose/Miuix assets, localized strings)
└── assets/
    └── xapps-module.zip         (4,733,531 B, 38 entries synced with module/, version=1.0.8.1, versionCode=149)
```

### 3.2 Root Module Layout (`XApps-1.0.8.1-thyme-a13.zip`)
```text
XApps-1.0.8.1-thyme-a13.zip
├── customize.sh                 (API >= 33 gate, HyperOS < 34 hotword minimization, API 34+ DSP staging, Google mount choice)
├── boot-completed.sh            (SDK >= 34 role guard, ADSP TFLM scan, GPP game sync, boot key/permission setup)
├── status.sh                    (su -v APatch-first BusyBox diagnostics)
├── sync-gpp-games.sh            (Hardware-gated Qualcomm GPP game whitelist sync)
├── system.prop                  (Module system properties)
├── uninstall.sh                 (Non-destructive rollback of double_click_power_key & key backups)
├── module.prop                  (id=xapps, name=XApps, version=1.0.8.1, versionCode=149, author=Leekin)
├── xapps.apk                    (Byte-identical copy of XApps-1.0.8.1-thyme-a13.apk)
├── META-INF/com/google/android/
│   ├── update-binary
│   └── updater-script
├── calendar/                    (GoogleCalendarSyncAdapter.apk, sync-setup.dex)
├── hotword-util/                (com.android.hotwordenrollment.common.util.jar)
└── system/                      (Privapp permissions, sysconfigs, AndroidAutoStub, hotword components)
```

---

## 4. Documentation Artifacts Accompanying Release

- [`README.md`](../README.md): Project overview, dual installation modes, LSPosed scope table, compatibility notes, and verified checksums.
- [`CHANGELOG.md`](../CHANGELOG.md): Full changelog from upstream `1.0` through `1.0.8` and `1.0.8.1-thyme-a13` (`v1.0.8.1-thyme-a13`).
- [`CREDITS.md`](../CREDITS.md), [`NOTICE`](../NOTICE), [`LICENSE`](../LICENSE): Full dual attribution (`@Leekin2` & `@thuanmazda`), upstream notices, OSM ODbL 1.0 boundary notice, and AGPL-3.0 copyleft compliance.
- [`docs/RELEASE_NOTES.md`](RELEASE_NOTES.md): `1.0.8.1` release notes, API 33 fixes, compatibility caveats, checksums, and upgrade/rollback instructions.
- [`docs/COMPATIBILITY_MATRIX.md`](COMPATIBILITY_MATRIX.md), [`docs/INSTALLATION_GUIDE.md`](INSTALLATION_GUIDE.md): Updated compatibility matrix and installation guide.

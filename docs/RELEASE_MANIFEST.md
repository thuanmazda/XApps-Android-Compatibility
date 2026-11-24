# Release Artifact Manifest: XApps v1.0.6-thyme-a13

**Project:** XApps Android Compatibility Edition (Multi-ROM Port)  
**Lead Developer:** [@Leekin2](https://github.com/Leekin2)  
**Port Maintainer:** [@thuanmazda](https://github.com/thuanmazda)  
**Version Tag:** `v1.0.6-thyme-a13`  
**Release Name:** XApps Android Compatibility Edition v1.0.6-thyme-a13  
**Target Baseline:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`) on HyperOS 1.0 China ROM (`V816.0.4.0.TGACNXM`)  
**Multi-ROM Platform Scope:** MIUI 13 through HyperOS 3.0 (Android 11 to 16 / API 30 to 36)  
**Date of Release:** November 24, 2026  
**License:** GNU Affero General Public License v3.0 (AGPL-3.0)  

---

## 1. GitHub Repository Publication Metadata

| Metadata Field | Value |
| :--- | :--- |
| **Suggested Repository Name** | `XApps-Android-Compatibility` |
| **Suggested Description** | Android compatibility port of XApps for MIUI 13/14 and HyperOS 1/2/3, maintained by @thuanmazda. |
| **Repository Visibility** | Public |
| **Default Branch** | `main` (or `android13-port`) |
| **Topics / Tags** | `xiaomi`, `hyperos`, `hyperos-1`, `hyperos-2`, `miui13`, `miui14`, `android13`, `android14`, `android15`, `lsposed`, `zygisk`, `kernelsu`, `magisk`, `apatch`, `thyme`, `mi-10s`, `snapdragon870` |
| **Upstream Fork Target** | `https://github.com/Leekin2/XApps` |
| **Release Tag** | `v1.0.6-thyme-a13` |
| **Release Title** | `XApps Android Compatibility Edition v1.0.6-thyme-a13` |

---

## 2. Release Binaries & Cryptographic Checksums

All official release artifacts have been built, verified, and cataloged:

| Binary Artifact | Format | Exact Size | SHA-256 Cryptographic Checksum | Target Use Case |
| :--- | :---: | :---: | :--- | :--- |
| **`XApps-1.0.6-thyme-a13.apk`** | Android Package | 9,153,092 B | `D7B9C1679AAF0D5A4DACF1B8F9B353F129CAE1AA9F93AA7D15FA218AB1E57150` | Production Release APK (R8-minified, `minSdk 33`, `arm64-v8a`) for APK-Only Mode or manual update. |
| **`XApps-1.0.6-thyme-a13.zip`** | Root Module ZIP | 11,412,895 B | `D5A05FA753BB4367A498072A256B0086CB73AB4DF2B0C338C37F7AFC7F21ACAA` | Flashable Multi-ROM Root Companion Module for KernelSU, KernelSU-Next, SukiSU, APatch, and Magisk. |
| **`XApps-1.0.6-thyme-a13-debug.apk`** | Android Package | 76,382,924 B | `BDFF61739BC467F70FDE5521BD21D798434155B3592692408EC3614D696C2277` | Diagnostic Debug APK with unstripped symbols and full logging for troubleshooting. |
| **`SHA256SUMS.txt`** | Plain Text | 240 B | `E6A2132DBC0451C8131378D0EB4B76C09CBE12EFE88D0090226305C01306C9B0` | Standard SHA-256 verification manifest. |

Verification command:
```bash
sha256sum -c SHA256SUMS.txt
```

---

## 3. Package Structure & Internal Layout

### 3.1 Release APK Layout (`XApps-1.0.6-thyme-a13.apk`)
```
XApps-1.0.6-thyme-a13.apk
├── AndroidManifest.xml          (minSdkVersion=33, targetSdkVersion=35, compileSdkVersion=36)
├── classes.dex                  (Core application, Miuix Compose UI, LSPosed entrypoints)
├── classes2.dex                 (Multi-ROM adapters, RomDetection, HookRegistry)
├── lib/
│   └── arm64-v8a/
│       ├── libdexkit.so         (Native DexKit pattern search engine)
│       └── ...
├── res/                         (Dynamic vector drawables, layouts, and strings)
└── assets/                      (Bundled system configurations and coordinate regions)
```

### 3.2 Root Module Layout (`XApps-1.0.6-thyme-a13.zip`)
```
XApps-1.0.6-thyme-a13.zip
├── customize.sh                 (Dynamic ROM detection, API 33 gate, HyperOS minimization)
├── module.prop                  (id=xapps, version=1.0.6-thyme-a13, minApi=33)
├── xapps.apk                    (Bundled XApps-1.0.6-thyme-a13.apk)
├── META-INF/
│   └── com/google/android/
│       ├── update-binary        (Magisk / KernelSU / APatch module installer)
│       └── updater-script
├── system/
│   ├── etc/
│   │   ├── permissions/         (Privapp whitelists for Google Services & Android Auto)
│   │   └── sysconfig/           (Google battery whitelists and power configs)
│   └── priv-app/
│       ├── AndroidAutoStub/
│       └── GoogleCalendarSync/
└── README.md
```

---

## 4. Documentation Artifacts Attached to Release

The following core documentation documents accompany this release:
- [`README.md`](../README.md): Primary public project overview, dual installation modes, LSPosed scope matrix, and troubleshooting.
- [`CHANGELOG.md`](../CHANGELOG.md): Comprehensive version changelog from upstream 1.0.2 to 1.0.6-thyme-a13.
- [`CREDITS.md`](../CREDITS.md): Full authorship attribution and upstream copyleft citations.
- [`NOTICE`](../NOTICE): Legal copyright notices and Section 5 substantial modifications list.
- [`docs/RELEASE_NOTES.md`](RELEASE_NOTES.md): Detailed architectural release notes.
- [`docs/COMPATIBILITY_MATRIX.md`](COMPATIBILITY_MATRIX.md): Complete 10-combination cross-ROM matrix.
- [`docs/INSTALLATION_GUIDE.md`](INSTALLATION_GUIDE.md): Step-by-step flashing and APK-only guide.
- [`docs/RECOVERY_GUIDE.md`](RECOVERY_GUIDE.md): Emergency bootloop recovery and rollback guide.
- [`docs/FINAL_RELEASE_AUDIT.md`](FINAL_RELEASE_AUDIT.md): Comprehensive quality and compliance audit.

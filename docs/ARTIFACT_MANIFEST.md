# XApps Android 13 Port — Release Artifact Manifest

**Device Target:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**OS Platform:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`) — Android 13 (API 33)  
**SoC Architecture:** Qualcomm Snapdragon 870 5G (`arm64-v8a`)  
**Release Tag:** `v1.0.6-thyme-a13`  
**Build Timestamp:** 2026-11-24  

---

## 1. Top-Level Release Artifacts

| File Name | File Size (Bytes) | SHA-256 Checksum | Classification |
| :--- | :--- | :--- | :--- |
| **`XApps-1.0.6-thyme-a13.apk`** | 9,153,092 | `F7DD7C0EF78B10AED0D7C479EB3880670A2922664BB10FC1B5F0C8D07964FB66` | Production Release APK (R8 Minified) |
| **`XApps-1.0.6-thyme-a13-debug.apk`** | 76,382,924 | `BDFF61739BC467F70FDE5521BD21D798434155B3592692408EC3614D696C2277` | Diagnostic Debug APK (Full Symbols) |
| **`XApps-1.0.6-thyme-a13.zip`** | 11,410,636 | `A9BD56D027CA30CFBC318FE251E868CAF49520AD9326FCB676EE3A162D1EFA09` | Flashable Root Module (Magisk / KernelSU / APatch) |
| **`SHA256SUMS.txt`** | 227 | Authoritative Checksum Record | Plaintext SHA-256 Registry |

---

## 2. Package Technical Metadata

### 2.1 APK Specifications (`XApps-1.0.6-thyme-a13.apk`)
- **Package Name:** `io.github.leekin2.xapps`
- **Application Label:** `XApps`
- **Version Name:** `1.0.6`
- **Version Code:** `146`
- **Minimum SDK:** `33` (Android 13 Tiramisu)
- **Target SDK:** `36` (Android 16 Vanilla Ice Cream extension)
- **Compile SDK:** `37` (Android SDK 37)
- **Build Tools:** `36.0.0`
- **Native ABI Filter:** `arm64-v8a` only (32-bit `armeabi-v7a` and `x86` stripped)
- **Embedded Native Library:** `lib/arm64-v8a/libdexkit.so`
- **LSPosed Specification:** `xposedmodule=true`, `xposedminversion=93`, `xposeddescription=XGoogle, XSecurity and XNotify in one module.`

---

## 3. Flashable Root Module Internal Manifest (`XApps-1.0.6-thyme-a13.zip`)

```text
XApps-1.0.6-thyme-a13.zip
├── module.prop                                          # Module metadata (id=xapps, v1.0.6)
├── customize.sh                                         # Installation script (API 33+ & arm64 checks)
├── common.sh                                            # Helper functions & LSPosed DB injection
├── service.sh                                           # Late-start service launcher
├── boot-completed.sh                                    # Post-boot initialization & assistant binder
├── post-fs-data.sh                                      # Post-fs-data NoMount preparation
├── uninstall.sh                                         # Non-destructive uninstallation & key restore
├── setup.sh                                             # Hotword enrollment helper
├── status.sh                                            # Dynamic module status reporter
├── systemize-aa.sh                                      # Android Auto privapp systemizer
├── grant-google.sh                                      # Google Services permission granter
├── mount-google.sh                                      # NoMount and replace mode logic
├── patch-audio.awk                                      # Audio policy patch engine
├── prepare-audio.sh                                     # SoundTrigger audio preparation
├── hotword-status.awk                                   # SoundTrigger state parser
├── androidauto-permissions.txt                          # Android Auto permission template
├── xapps.apk                                            # Embedded release APK (9,153,092 B)
├── calendar/
│   ├── GoogleCalendarSyncAdapter.apk                    # Google Calendar sync provider stub
│   └── sync-setup.dex                                   # Sync account registration dex
├── META-INF/
│   └── com/google/android/
│       ├── update-binary                                # Magisk / KernelSU busybox installer
│       └── updater-script                               # Dummy updater-script
└── system/
    └── product/
        ├── framework/
        │   └── com.android.hotwordenrollment.common.util.jar
        ├── priv-app/
        │   ├── AndroidAutoStub/
        │   │   └── AndroidAutoStub.apk
        │   ├── HotwordEnrollmentXGoogle/
        │   │   └── HotwordEnrollmentXGoogleHEX.apk
        │   ├── HotwordEnrollmentYGoogle/
        │   │   └── HotwordEnrollmentYGoogleHEX.apk
        │   └── GoogleQuickSearchBox/
        │       └── .replace                             # Replace mode marker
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

## 4. Verification & Signing Details

- **Signing Config:** Production aligned and signed with Android v1, v2, and v3 signature schemes.
- **Archive Verification:** Validated with `zipfile.ZipFile.testzip()` (CRC32 checked, zero bad files).
- **Automated Verification:** Verified against 10/10 automated regression suites (`tests/run_automated_tests.py`).

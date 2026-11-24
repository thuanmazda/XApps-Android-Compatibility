# XApps (Android Compatibility Edition & Multi-ROM Port)

[![License: AGPL-3.0](https://img.shields.io/badge/License-AGPL_3.0-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-11%20to%2016%20(API%2030--36)-green.svg)](docs/COMPATIBILITY_MATRIX.md)
[![Xiaomi ROM](https://img.shields.io/badge/Xiaomi-MIUI%2013%20--%20HyperOS%203.0-orange.svg)](docs/COMPATIBILITY_MATRIX.md)
[![Device Baseline](https://img.shields.io/badge/Baseline-Xiaomi%20Mi%2010S%20(thyme)-red.svg)](docs/RELEASE_NOTES.md)
[![Automated Tests](https://img.shields.io/badge/Tests-14%2F14%20Passing-brightgreen.svg)](tests/)

**Unified Xiaomi system integration suite combining XGoogle, XSecurity, and XNotify into a single high-performance LSPosed module and root companion.**

---

## Authorship & Attribution

XApps Android Compatibility Edition is a collaborative open-source evolution of the upstream XApps project:

- **Original Creator & Lead Developer:** **[@Leekin2](https://github.com/Leekin2)**
  - Authored the unified XApps platform, XSecurity, and XNotify subsystems.
  - Original Repository: [https://github.com/Leekin2/XApps](https://github.com/Leekin2/XApps)
- **Port Maintainer & Compatibility Editor:** **[@thuanmazda](https://github.com/thuanmazda)**
  - Android 13 (`minSdk 33`) compatibility port for **Xiaomi Mi 10S (`thyme`)** on HyperOS 1.0 (`V816.0.4.0.TGACNXM`).
  - Architecture of the **Multi-ROM Compatibility Engine** spanning 5 Xiaomi generations (MIUI 13 through HyperOS 3.0 / Android 11 to 16).
  - VersionAwareHookRegistry, DynamicResourceResolver, root module minimization, and unified 14-suite automated test harness.

*Licensed under the GNU Affero General Public License v3.0 (AGPL-3.0). See [LICENSE](LICENSE), [NOTICE](NOTICE), and [CREDITS.md](CREDITS.md) for complete details.*

---

## Supported Software & Hardware Matrix

| Parameter | Baseline Target | Extended Multi-ROM Scope |
| :--- | :--- | :--- |
| **Primary Device** | **Xiaomi Mi 10S (`thyme` / `M2102J2SC`)** | Qualcomm Snapdragon 870 / 888 / 8 Gen 1 / 8 Gen 2 / 8 Gen 3 / Dimensity |
| **Architecture** | `arm64-v8a` | `arm64-v8a` |
| **ROM Base** | **Xiaomi HyperOS 1.0 China ROM (`V816.0.4.0.TGACNXM`)** | **MIUI 13**, **MIUI 14**, **HyperOS 1.0**, **HyperOS 2.0**, **HyperOS 3.0** |
| **Android Versions** | **Android 13 (API 33)** | **Android 11 (API 30)** through **Android 16 (API 36)** |
| **Root Managers** | KernelSU, KernelSU-Next, SukiSU, APatch, Magisk | KernelSU, KernelSU-Next, SukiSU, APatch, Magisk |
| **ART Hook Engine** | LSPosed (Zygisk / API 102) | LSPosed (v1.9.2+ or JingMatrix modern fork) |

For comprehensive cross-ROM and cross-Android validation details, see [docs/COMPATIBILITY_MATRIX.md](docs/COMPATIBILITY_MATRIX.md).

---

## Subsystem Overview

XApps consists of three modular subsystems. Each can be independently toggled from the home dashboard; deactivated subsystems remain unhooked and consume zero system resources.

```
                              ┌───────────────────────────────────┐
                              │     XApps Unified Dashboard       │
                              │     (io.github.leekin2.xapps)     │
                              └─────────────────┬─────────────────┘
                                                │
                 ┌──────────────────────────────┼──────────────────────────────┐
                 ▼                              ▼                              ▼
      ┌──────────────────────┐       ┌──────────────────────┐       ┌──────────────────────┐
      │       XGoogle        │       │      XSecurity       │       │       XNotify        │
      ├──────────────────────┤       ├──────────────────────┤       ├──────────────────────┤
      │ • Assistant / Gemini │       │ • SecurityCenter Mod │       │ • Tablet Sync        │
      │ • Circle to Search   │       │ • Game Turbo Unlocks │       │ • Unified QuickReply │
      │ • Lens Camera Button │       │ • Real Battery Stats │       │ • RemoteInput Engine │
      │ • Hey Google Hotword │       │ • VoLTE / VoNR Check │       │ • Pairing Encryption │
      │ • Photos Unlimited   │       │ • Worldwide Find Dev │       │ • Autostart Guard    │
      │ • Maps Timeline Fix  │       │ • Refresh Rate Lock  │       │                      │
      │ • Wallet Double-Tap  │       │ • Privacy Switches   │       │                      │
      └──────────────────────┘       └──────────────────────┘       └──────────────────────┘
```

### 1. XGoogle
- **Power Button Interception:** Seamless Google Assistant or Gemini launch on long-press with hardware debouncing; fully preserves Xiaomi power menu fallback.
- **Circle to Search (Omni):** Long-press navigation handle or pill to trigger visual search, with automated Android 13 `SurfaceControl`/`UiAutomation` screenshot fallback.
- **Google Lens Camera Integration:** Dynamic resource scanner injects Lens trigger into Xiaomi Camera (`com.android.camera`) v4.5 and v5.0+ without crashing.
- **Voice Match & Hey Google:** Native GMS hotword integration without background recording or battery drain.
- **Google Services China Unlocks:** Removes region restrictions on Google Services Framework, Google Photos unlimited cloud storage profile spoofing, and Google Maps Timeline tracking fix.

### 2. XSecurity
- **SecurityCenter Unlocks:** Non-intrusive hook layer removing application install delays and app-to-app launch confirmation prompts.
- **Game Turbo & Performance:** Unlocks high refresh rate profiles and video toolbox shortcuts while respecting Xiaomi hardware limits.
- **Authentic Battery Health:** Queries kernel sysfs nodes (`/sys/class/power_supply/bms/`) and `IBatteryStats` for genuine battery capacity telemetry; strictly prohibits fabricated health percentages.
- **VoLTE & VoNR Modern Carrier Telemetry:** Verified IMS/modem status without false advertising on unsupported modems.
- **Find Device Worldwide Fix:** Overcomes Baidu Map regional limitations, delivering instant street address reporting to `i.mi.com/find`.
- **System Tweaks:** Seconds on status bar clock, Extend Unlock (Smart Lock) restoration, and touch-blocking fix for Google motion cues.

### 3. XNotify
- **Cross-Device Notification Sync:** Seamless phone-to-tablet notification forwarding using encrypted peer-to-peer communication.
- **Universal Quick Reply:** Standardized `RemoteInput` intent dispatching allowing inline replies from any notification shade.
- **HyperOS Background Reliability:** Compliant with Android 13 runtime notification permissions with battery optimization safeguards.

---

## Installation Modes

XApps supports two distinct installation topologies:

### Mode A: Root Companion Mode (Recommended)
*Installs the APK, automatically enables LSPosed hooks, registers recommended app scopes, and sets up privileged GMS permissions.*

1. Download `XApps-1.0.6-thyme-a13.zip` from [Releases](https://github.com/thuanmazda/XApps/releases).
2. Open your root manager (**KernelSU**, **APatch**, or **Magisk**).
3. Flash `XApps-1.0.6-thyme-a13.zip` via the Modules tab.
4. Reboot the device.
5. Launch **XApps**, configure your desired features, and grant optional permissions.

### Mode B: APK-Only Mode (Zero-Overlay / Maximum Security)
*Ideal for users who prioritize root-safety, Mobile Banking compatibility, and zero system partition modifications.*

1. Download `XApps-1.0.6-thyme-a13.apk` from [Releases](https://github.com/thuanmazda/XApps/releases).
2. Install the APK normally via your file manager or ADB:
   ```bash
   adb install -r XApps-1.0.6-thyme-a13.apk
   ```
3. Open **LSPosed Manager**, locate **XApps**, and enable the module.
4. Configure the LSPosed Scope according to your enabled features (see table below).
5. Reboot the device to activate hooks.

---

## Recommended LSPosed Scope Configuration

| Target Package | Recommended For | Subsystem |
| :--- | :--- | :--- |
| `android` (System Framework) | Power key interception, Smart Lock, system hooks | XGoogle / XSecurity |
| `com.android.systemui` | Circle to Search, navigation bar, clock seconds | XGoogle / XSecurity |
| `com.miui.securitycenter` | SecurityCenter unlocks, Game Turbo, battery stats | XSecurity |
| `com.miui.powerkeeper` | Refresh rate lock, performance profile fixes | XSecurity |
| `com.android.camera` | Google Lens camera shortcut injection | XGoogle |
| `com.google.android.googlequicksearchbox` | Google Assistant, Gemini, Hey Google | XGoogle |
| `com.google.android.apps.photos` | Unlimited Google Photos backup profile | XGoogle |
| `com.xiaomi.finddevice` | Worldwide street address reporting fix | XSecurity |
| `com.miui.securityadd` | Game Turbo in-game sidebar tools | XSecurity |

---

## Verified Release Artifacts

| File Name | Format | Size | SHA-256 Checksum |
| :--- | :--- | :--- | :--- |
| **`XApps-1.0.6-thyme-a13.apk`** | Release APK | ~9.15 MB | `D7B9C1679AAF0D5A4DACF1B8F9B353F129CAE1AA9F93AA7D15FA218AB1E57150` |
| **`XApps-1.0.6-thyme-a13.zip`** | Root Module ZIP | ~11.41 MB | `D5A05FA753BB4367A498072A256B0086CB73AB4DF2B0C338C37F7AFC7F21ACAA` |
| **`XApps-1.0.6-thyme-a13-debug.apk`** | Debug APK | ~76.38 MB | `BDFF61739BC467F70FDE5521BD21D798434155B3592692408EC3614D696C2277` |

Verify checksums using PowerShell or bash:
```powershell
Get-FileHash -Algorithm SHA256 XApps-1.0.6-thyme-a13.apk
```

---

## Troubleshooting & FAQ

### 1. Power key does not trigger Google Assistant
- Ensure `android` (System Framework) is ticked in LSPosed scope.
- Verify that **Google** is set as your default Digital Assistant app in Android Settings (`Settings → Apps → Manage apps → Default apps → Assist & voice input`).
- Verify that the XGoogle master switch and "Power button Assistant" switch are turned on.

### 2. Circle to Search does not activate
- Ensure `com.android.systemui` is checked in the LSPosed scope.
- If using 3-button navigation, Circle to Search requires holding the Home button. On full-screen gestures, hold the navigation bar pill.
- On Android 13, the fallback screenshot engine captures the screen immediately; ensure screen overlay permissions are allowed if prompted.

### 3. Banking or Integrity Apps Fail
- XApps contains **zero** root-hiding or detection-bypass code. It will never interfere with SafetyNet, Play Integrity, or banking applications.
- If an app detects root, ensure your root manager (KernelSU/APatch/Magisk) uses its native deny-list / umount mechanisms. Alternatively, use **APK-Only Mode** which leaves system partitions 100% untouched.

---

## Uninstallation & Safe Recovery

### Removing Root Companion Module:
1. Open your root manager (**KernelSU** / **APatch** / **Magisk**).
2. Locate **XApps** in the Modules tab and tap **Remove**.
3. Reboot the device.
4. The companion installer automatically restores the stock power key and navigation handle handlers.

### Emergency Recovery (Bootloop / Safe Mode):
- **KernelSU / APatch:** Hold Volume Down during boot to trigger Safe Mode; all modules will be deactivated.
- **Magisk:** Flash `magisk_module_uninstaller.zip` or remove `/data/adb/modules/xapps` via TWRP/OrangeFox recovery terminal:
  ```sh
  rm -rf /data/adb/modules/xapps
  ```

---

## Building from Source

### Prerequisites:
- JDK 21 (OpenJDK 21 or Android Studio JBR)
- Android SDK with Platforms `android-33` through `android-35`
- Gradle 9.3.1 (wrapper included)

### Build Commands:
```powershell
# Set JAVA_HOME
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# Clean build and compile Release APK
.\gradlew :app:assembleMi10sAndroid13Release

# Package root module ZIP
python packaging/package_release.py

# Run comprehensive 14-suite automated tests
python tests/run_automated_tests.py
```

---

## Disclaimer & Legal Notice

- **Not Affiliated:** XApps is an independent open-source research and customization project. It is not affiliated with, endorsed by, or authorized by **Xiaomi Inc.** or **Google LLC**.
- **Trademarks:** "Xiaomi", "MIUI", "HyperOS", and "Mi" are registered trademarks of Xiaomi Inc. "Android", "Google", "Google Assistant", "Gemini", and "Google Lens" are trademarks of Google LLC.
- **Copyleft License:** Distributed under the **GNU Affero General Public License v3.0 (AGPL-3.0)**. See [`LICENSE`](LICENSE) for terms.

---

## Türkçe Özeti

**Xiaomi Mi 10S (`thyme`) ve Multi-ROM (MIUI 13 - HyperOS 3.0 / Android 11 - 16) için XApps Android Uyumluluk Sürümü.**

- **Orijinal Geliştirici:** [@Leekin2](https://github.com/Leekin2/XApps)
- **Android 13 Portu & Multi-ROM Uyarlaması:** [@thuanmazda](https://github.com/thuanmazda)
- **Özellikler:** Güç tuşunda Google Asistan/Gemini, Daire Çizerek Arama (Circle to Search), Kamera Lens butonu, Güvenlik Merkezi kilit açmaları, gerçek batarya sağlığı, evrensel bildirim yanıtı ve root modülü minimizasyonu.
- **Kurulum:** KernelSU/Magisk/APatch ile ZIP modülü olarak veya doğrudan bağımsız APK (LSPosed) olarak kurulabilir.
- **Lisans:** AGPL-3.0. Ayrıntılar için [CREDITS.md](CREDITS.md) ve [CHANGELOG.md](CHANGELOG.md) dosyalarına göz atın.

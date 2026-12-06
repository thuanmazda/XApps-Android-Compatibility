# XApps (Android Compatibility Edition & Multi-ROM Port)

[![License: AGPL-3.0](https://img.shields.io/badge/License-AGPL_3.0-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-11%20to%2016%20(API%2030--36)-green.svg)](docs/COMPATIBILITY_MATRIX.md)
[![Xiaomi ROM](https://img.shields.io/badge/Xiaomi-MIUI%2013%20--%20HyperOS%203.0-orange.svg)](docs/COMPATIBILITY_MATRIX.md)
[![Device Baseline](https://img.shields.io/badge/Baseline-Xiaomi%20Mi%2010S%20(thyme)-red.svg)](docs/RELEASE_NOTES.md)
[![Automated Tests](https://img.shields.io/badge/Tests-15%2F15%20Passing-brightgreen.svg)](tests/)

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
  - VersionAwareHookRegistry, DynamicResourceResolver, root module minimization, upstream 1.0.7/1.0.8 API 33 adaptations, and unified 15-suite automated test harness.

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
| **ART Hook Engine** | LSPosed 2.x (Zygisk / API 102, e.g., `v2.2.1`) | LSPosed 2.x (API 102; e.g., JingMatrix LSPosed 2.x) |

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
- **Google Wallet Power Double-Press (`v1.0.6-thyme-a13.1` / `1.0.6.1` Hotfix):** Verified on Xiaomi Mi 10S HyperOS 1.0 China (Android 13 / API 33, APatch + LSPosed 2.2.1). Double-pressing the physical power button (`<300ms`) launches Google Wallet QuickDraw (`PresentationModeActivity`) from lock screen or screen-off while preserving genuine lock-screen PIN/biometric authentication, stock HyperOS behavior when disabled, and Play Integrity / DroidGuard isolation. *(Known limitation: HyperOS Settings picker UI `PowerKeyWalletOption` remains HyperOS 2+ only; Wallet double-press works directly via **XApps -> XGoogle -> Lock screen shortcuts -> Google Wallet**.)*
- **Circle to Search (Omni):** Long-press navigation handle or pill to trigger visual search, with automated Android 13 `SurfaceControl`/`UiAutomation` screenshot fallback.
- **Google Lens Camera Integration:** Dynamic resource scanner injects Lens trigger into Xiaomi Camera (`com.android.camera`) v4.5 and v5.0+ without crashing.
- **Voice Match & Hey Google:** Native GMS hotword integration without background recording or battery drain.
- **Google Services China Unlocks & Maps Boundary (`v1.0.6-thyme-a13.2` / `1.0.6.2` Hotfix):** Removes region restrictions on Google Services Framework, Google Photos unlimited storage profile spoofing, Google Maps Timeline tracking with an accurate OpenStreetMap Mainland China + Hainan GCJ-02 boundary polygon (`WgsRegions.inMainlandChina`, leaving Vietnam and all non-Mainland regions unperturbed WGS-84), Android 13 `GeocoderProxy` deoptimization in `LocationHooks`, and an API 34+ `PasskeyHooks.hookSecurity` guard eliminating `IllegalAccessError` in SecurityCenter on Android 13.

### 2. XSecurity
- **SecurityCenter Unlocks:** Non-intrusive hook layer removing application install delays, app-to-app launch confirmation prompts, and SIM verification success dialogs (`BOOT | MAIN` process mask + superclass `onCreate` lookup in `1.0.6.2`).
- **Game Turbo & Performance:** Unlocks high refresh rate profiles and video toolbox shortcuts while respecting Xiaomi hardware limits.
- **Authentic Battery Health:** Queries kernel sysfs nodes (`/sys/class/power_supply/bms/`) and `IBatteryStats` for genuine battery capacity telemetry; strictly prohibits fabricated health percentages.
- **Global VoLTE / VoNR Icons, SIM Menus & Control Center Data Usage (`v1.0.6-thyme-a13.2` / `1.0.6.2` Hotfix):** Adds HyperOS 1.0 (API 33) `ImsIconHooks` fallback for global VoLTE/VoNR status bar icons alongside HyperOS 2–4 hooks, extends `PhoneHooks` with 5G/VoNR CarrierConfig display keys while strictly respecting SA/VoNR hardware support, restores Control Center monthly mobile data usage (displayed on the Mobile Data tile while Mobile Data is **ON**), cleans up API 33 `PrivacyHooks` optional-target logging, and adds parasitic LSPosed 2.x + SystemUI/Phone restart support.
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

1. Download `XApps-1.0.8.2-thyme-a13.zip` from [Releases (`v1.0.8.2-thyme-a13`)](https://github.com/thuanmazda/XApps-Android-Compatibility/releases/tag/v1.0.8.2-thyme-a13).
2. Open your root manager (**KernelSU**, **APatch**, or **Magisk**).
3. Flash `XApps-1.0.8.2-thyme-a13.zip` via the Modules tab.
4. Reboot the device.
5. Launch **XApps**, configure your desired features, and grant optional permissions.

### Mode B: APK-Only Mode (Zero-Overlay / Maximum Security)
*Ideal for users who prioritize root-safety, Mobile Banking compatibility, and zero system partition modifications.*

1. Download `XApps-1.0.8.2-thyme-a13.apk` from [Releases (`v1.0.8.2-thyme-a13`)](https://github.com/thuanmazda/XApps-Android-Compatibility/releases/tag/v1.0.8.2-thyme-a13).
2. Install the APK normally via your file manager or ADB (signature-compatible in-place upgrade over `v1.0.6-thyme-a13*` / `v1.0.8.1-thyme-a13`):
   ```bash
   adb install -r XApps-1.0.8.2-thyme-a13.apk
   ```
3. Open **LSPosed Manager**, locate **XApps**, and enable the module.
4. Configure the LSPosed Scope according to your enabled features (see table below).
5. Reboot the device to activate hooks.

---

## Recommended LSPosed Scope Configuration

| Target Package | Recommended For | Subsystem |
| :--- | :--- | :--- |
| `android` (System Framework) | Power key Assistant & Wallet double-press, Location/Geocoder selection, Smart Lock, system hooks | XGoogle / XSecurity |
| `com.android.systemui` | Circle to Search, navigation bar, Wallet shortcut receiver, Global VoLTE/VoNR icons, Control Center data usage, clock seconds | XGoogle / XSecurity |
| `com.android.phone` | VoLTE / VoWiFi / VoNR SIM settings menus & CarrierConfig overrides | XSecurity |
| `com.google.android.apps.maps` | Google Maps Timeline & Mainland-only GCJ-02 boundary (`1.0.6.2` hotfix) | XGoogle |
| `com.google.android.apps.walletnfcrel` | Google Wallet lock-screen QuickDraw preview & auth prompt *(required when Wallet switch is enabled)* | XGoogle |
| `com.miui.securitycenter` | SecurityCenter unlocks, Per-App Network Controls, Data Usage provider, Game Turbo, battery stats | XSecurity |
| `com.miui.powerkeeper` | Refresh rate lock, performance profile fixes | XSecurity |
| `com.android.camera` | Google Lens camera shortcut injection | XGoogle |
| `com.google.android.googlequicksearchbox` | Google Assistant, Gemini, Hey Google | XGoogle |
| `com.google.android.apps.photos` | Unlimited Google Photos backup profile | XGoogle |
| `com.xiaomi.finddevice` | Worldwide street address reporting fix | XSecurity |
| `com.miui.securityadd` | Game Turbo in-game sidebar tools | XSecurity |
| `com.mobiletools.systemhelper`, `com.miui.systemAdSolution` | Optional XSecurity Privacy switches *(Note: `com.xiaomi.registration` & `com.miui.misightservice` are absent on Mi 10S HyperOS 1.0 China)* | XSecurity |

---

## Verified Release Artifacts (`v1.0.8.2-thyme-a13` / `1.0.8.2`)

| File Name | Format | Exact Size | SHA-256 Checksum |
| :--- | :--- | :--- | :--- |
| **`XApps-1.0.8.2-thyme-a13.apk`** | Release APK (R8-minified, `versionCode=150`) | 9,614,708 B (~9.17 MiB) | `EE3B8A6CF9A727F7742BED0E1A0D666291F9516C80FD324AF364CA1A69A652D0` |
| **`XApps-1.0.8.2-thyme-a13.zip`** | Root Module ZIP (`id=xapps`, `versionCode=150`) | 11,653,102 B (~11.11 MiB) | `1067856FA2306615D26A333F3AB5877F22BA117D16B8FB5F75195F6E343CF39D` |
| **`XApps-1.0.8.2-thyme-a13-debug.apk`** | Debug APK (unstripped symbols) | 77,336,095 B (~73.75 MiB) | `A1AF1BF954C81FCC089BF099DA1DCA186B2D6FB4A51014AC5E0DEDF64EA6D38E` |

Verify checksums using PowerShell or bash:
```powershell
Get-FileHash -Algorithm SHA256 XApps-1.0.8.2-thyme-a13.apk
```

---

## Troubleshooting & FAQ

### 1. Power key does not trigger Google Assistant
- Ensure `android` (System Framework) is ticked in LSPosed scope.
- Verify that **Google** is set as your default Digital Assistant app in Android Settings (`Settings → Apps → Manage apps → Default apps → Assist & voice input`).
- Verify that the XGoogle master switch and "Power button Assistant" switch are turned on.

### 2. Google Wallet double-press power button notes & known limitations
- Enable **Google Wallet** inside **XApps → XGoogle → Lock screen shortcuts → Google Wallet** and perform a full reboot after updating so `system_server` loads the HyperOS 1.0 hooks.
- Ensure `android` (`system_server`), `com.android.systemui`, and `com.google.android.apps.walletnfcrel` are checked in LSPosed scope.
- **Known limitation (HyperOS 1.0):** HyperOS's native Settings picker entry (`PowerKeyWalletOption` / `DoubleClickPowerKeySettingsActivity`) is **HyperOS 2+ only**. On HyperOS 1.0, Google Wallet will not appear inside HyperOS's system double-press picker UI — instead, toggle Google Wallet directly inside XApps, which manages `double_click_power_key=launch_QAW_wallet` and restores your previous setting when turned off.
- **Manual checks:** Lock-screen/screen-off QuickDraw launch, single-press/disabled fallback, auth preservation, and reboot persistence are live-verified on Mi 10S HyperOS 1.0 (`docs/PHASE_17_QA_REPORT.md`); physical biometric/NFC POS tap-to-pay and in-app toggle round-trip remain on the user checklist.

### 3. VoLTE / VoNR status bar icons, Control Center Data Usage & Google Maps (`1.0.6.2` Hotfix)
- **VoLTE / VoNR Icons (`ImsIconHooks` & `PhoneHooks`):** Ensure `com.android.systemui` and `com.android.phone` are in LSPosed scope and restart both (or reboot). VoNR switches and status bar icons strictly follow modem SA + VoNR hardware capability and active IMS registration; icons are never faked when unregistered.
- **Control Center Data Usage (`DATA_USAGE`):** Ensure `com.miui.securitycenter` (including `.remote`) is in scope; on HyperOS 1.0 Control Center, monthly data usage renders on the Mobile Data tile **only while Mobile Data is ON**.
- **Google Maps Location (`TimelineHooks` / `Gcj02` / `LocationHooks`):** In `1.0.6.2`, GCJ-02 coordinate shifting applies strictly inside Mainland China + Hainan (excluding HK/Macao/Taiwan), leaving Vietnam and all non-Mainland locations untouched WGS-84. Force-stop Google Maps after updating, and reboot once so `system_server` loads Android 13 `GeocoderProxy` deoptimization.

### 4. Circle to Search does not activate
- Ensure `com.android.systemui` is checked in the LSPosed scope.
- If using 3-button navigation, Circle to Search requires holding the Home button. On full-screen gestures, hold the navigation bar pill.
- On Android 13, the fallback screenshot engine captures the screen immediately; ensure screen overlay permissions are allowed if prompted.

### 5. Banking or Integrity Apps Fail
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

# Clean build and compile Release & Debug APKs
.\gradlew clean :app:assembleMi10sAndroid13Release :app:assembleMi10sAndroid13Debug

# Package root module ZIP and SHA256SUMS.txt
python tools/package_release.py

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

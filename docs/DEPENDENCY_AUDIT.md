# DEPENDENCY & TOOLCHAIN AUDIT

**Project:** XApps Android 13 Compatibility Port  
**Target Device:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Target Platform:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`) — Android 13 / API 33  
**Audit Scope:** Full repository source code, build scripts, native binaries, and framework dependencies.  

---

## 1. Toolchain & Runtime Versions

| Component | Upstream Configured Version | Build Environment Verified | Evidence / Location |
|---|---|---|---|
| **Gradle** | 9.3.1 | 9.3.1 | `gradle/wrapper/gradle-wrapper.properties` (`distributionUrl`) |
| **Android Gradle Plugin (AGP)** | 9.1.1 | 9.1.1 | `build.gradle` (`id 'com.android.application' version '9.1.1'`) |
| **Kotlin Compiler** | 2.2.21 | 2.2.21 (bundled in Gradle 9.3.1) | Gradle runtime environment |
| **Kotlin Compose Plugin** | 2.4.20 | 2.4.20 | `build.gradle` (`id 'org.jetbrains.kotlin.plugin.compose' version '2.4.20'`) |
| **Java Source Compatibility** | Java 17 (`VERSION_17`) | Java 17 D8 desugaring enabled | `library.gradle`, `app/build.gradle` (`compileOptions`) |
| **Java Target Compatibility** | Java 17 (`VERSION_17`) | Java 17 bytecode output | `library.gradle`, `app/build.gradle` (`compileOptions`) |
| **Host JDK** | OpenJDK 21 | OpenJDK 21.0.10 JBR | `C:\Program Files\Android\Android Studio\jbr` |
| **Android Build Tools** | 36.0.0 | 36.0.0 | `library.gradle`, `app/build.gradle` (`buildToolsVersion '36.0.0'`) |
| **Android Compile SDK** | Release 37 | Release 37 (`android-37.0` installed) | `library.gradle` (`compileSdk { version = release(37) }`) |

---

## 2. SDK Version Specifications

| Setting | Upstream Baseline | Port Target (Android 13) | Impact / Assessment |
|---|---|---|---|
| **`minSdk`** | 35 (Android 15) | **33 (Android 13)** | Upstream locked to Android 15. Enforcing `minSdk 33` allows installation and operation on `thyme`. |
| **`targetSdk`** | 36 (Android 16) | **36** (or 33/34) | Kept at 36; runtime checks handle version-specific behaviors. |
| **`compileSdk`** | 37 (Android 17) | **37** | Kept at 37 for modern stub definitions and D8 desugaring capabilities. |
| **Version Code** | 146 | 146 | `build.gradle` (`rootProject.ext.xappsVersionCode`) |
| **Version Name** | 1.0.6 | 1.0.6 | `build.gradle` (`rootProject.ext.xappsVersionName`) |

---

## 3. LSPosed & Hooking Framework Dependencies

XApps relies on **modern LibXposed (API 102)** rather than legacy XposedBridge APIs.

| Dependency | Scope / Coordinate | Purpose | Used In Modules |
|---|---|---|---|
| **`libxposed:api`** | `compileOnly 'io.github.libxposed:api:102.0.0'` | Core hook annotations, `XposedModule`, and lifecycle hooks. | `app`, `common`, `xgoogle`, `xsecurity`, `xnotify` |
| **`libxposed:service`** | `api 'io.github.libxposed:service:102.0.0'` | Inter-process preference exchange (`XposedProvider`). | `common`, `app` |
| **`libxposed:interface`** | `implementation 'io.github.libxposed:interface:102.0.0'` | Dynamic interface wrappers and method hooking hooks. | `xgoogle`, `xsecurity` |

### LSPosed Provider Declaration:
- **Location:** `app/src/main/AndroidManifest.xml` (lines 34–35)
  ```xml
  <provider android:name="io.github.libxposed.service.XposedProvider"
      android:authorities="io.github.leekin2.xapps.XposedService" android:exported="true" />
  ```
- **Service Hub IPC:**
  - `common/src/main/java/io/github/leekin2/xapps/common/ServiceHub.java` handles service binding, preference syncing, and status queries between client processes and the LSPosed daemon.

---

## 4. Native Libraries & ABI Requirements

- **Configured ABI Filter:** `arm64-v8a` only (`ndk { abiFilters 'arm64-v8a' }` in `app/build.gradle`).
- **Target Hardware Architecture:** Xiaomi Mi 10S uses Qualcomm Snapdragon 870 5G (`SM8250-AC`), which is 64-bit ARMv8.2-A (`arm64-v8a`). 32-bit legacy (`armeabi-v7a`) is not packaged or needed.
- **Embedded Native Shared Objects:**
  1. **`libdexkit.so`** (v2.3.0 from `org.luckypray:dexkit:2.3.0`):
     - High-performance native DEX search engine.
     - Locates obfuscated classes, methods, and strings dynamically in memory and APK files.
     - Packaged in `app-release.apk` under `lib/arm64-v8a/libdexkit.so`.
  2. **`libandroidx.graphics.path.so`**:
     - Fast vector path calculation library for AndroidX graphics.
     - Packaged under `lib/arm64-v8a/libandroidx.graphics.path.so`.

---

## 5. Third-Party Library & Compose Dependencies

| Dependency | Version | License | Role |
|---|---|---|---|
| **AndroidX Compose BOM** | `2026.09.00` | Apache-2.0 | Core UI rendering engine for Settings and Dashboard. |
| **Material 3** | `1.5.0-alpha28` | Apache-2.0 | Material Design components. |
| **Miuix UI (`miuix-ui`)** | `0.9.4` (top.yukonga.miuix.kmp) | Apache-2.0 | HyperOS/MIUI native look-and-feel UI components. |
| **Miuix Preference (`miuix-preference`)** | `0.9.4` | Apache-2.0 | HyperOS style grouped preferences cards and toggle switches. |
| **Miuix Blur (`miuix-blur`)** | `0.9.4` | Apache-2.0 | Real-time Gaussian background blur for HyperOS style sheets. |
| **DexKit** | `2.3.0` | Apache-2.0 / LGPL | Dynamic symbol recovery from obfuscated Xiaomi system APKs. |

---

## 6. Xiaomi Framework & System Package Dependencies

The following Xiaomi system applications and framework components are targeted by XApps:

| Target Package / Process | Subsystem | Features Dependent On It |
|---|---|---|
| **`android`** (`system_server`) | Android Core Framework | CorePatch, DisplayPolicy, DarkMode, Clipboard whitelist, Passkey, Location accuracy, Signal model. |
| **`com.android.systemui`** | HyperOS SystemUI | Clock seconds, Extend Unlock (Smart Lock), IMS VoLTE/VoNR icons, Lockscreen PIN scramble, Quick reply. |
| **`com.android.settings`** | HyperOS Settings | Dark mode individual app search, Passkey picker, Battery health. |
| **`com.miui.securitycenter`** | Xiaomi Security Center | Video toolbox extra shortcuts, Game Turbo unlocks, Battery ranking, Screen time, Permission no-wait. |
| **`com.miui.securityadd`** | Game Turbo & Security Extension | Game Center ad block, Game Turbo macro/network tools. |
| **`com.miui.powerkeeper`** | Power Keeper | Display refresh rate enforcement in battery saver. |
| **`com.xiaomi.joyose`** | Joyose Performance Service | GPU tuner unlocks, thermal cloud control block. |
| **`com.android.updater`** | HyperOS System Updater | OTA validation bypass, auto-update dialog disable. |
| **`com.android.thememanager`** | HyperOS Theme Manager | Third-party theme crack, theme reset fix. |
| **`com.xiaomi.finddevice`** | Xiaomi Find Device | Worldwide street address geocoding, Google map layer, Route chooser. |
| **`com.miui.voiceassist`** | XiaoAI Voice Assistant | Power-key assistant redirection, Nav-handle Circle to Search gesture interception. |
| **`com.milink.service`** | HyperOS Interconnectivity (MiLink) | Tablet cross-device notification sync, heads-up forwarding. |
| **`com.google.android.googlequicksearchbox`** | Google App | Google Assistant / Gemini, Google Lens, Live Translate, Circle to Search. |
| **`com.google.android.gms`** | Google Play Services | Passkey FIDO authentication, Google Play location provider, Google Wallet NFC. |
| **`com.google.android.projection.gearhead`** | Android Auto | Systemization and automotive projection role. |

---

## 7. Module Inspection Matrix

```
XApps
├── app (Unified Application & Master LSPosed Module)
│   ├── build.gradle: Application plugin, compose, minSdk 35 (Audit: lower to 33)
│   ├── AndroidManifest.xml: Launcher alias, LSPosed XposedProvider, REQUEST_DELETE_PACKAGES
│   └── src/main/java: Parts.java, ScopeWriter.java, XAppsApp.java, XAppsModule.java
├── common (Shared Utilities & Service Hub)
│   ├── build.gradle: Library plugin, libxposed api/service
│   └── src/main/java: ServiceHub.java (Cross-process IPC)
├── xgoogle (Google Services Integration & HyperOS Assistant Hooks)
│   ├── build.gradle: Library plugin, DexKit, Miuix Compose
│   ├── AndroidManifest.xml: SHOW_ASSISTANT signature permission, KeyguardLaunchActivity, QS Tiles
│   └── src/main: HookInstaller, PowerKeyAssistantHooks, ContextualSearchHooks, OkGoogleHotword
├── xsecurity (HyperOS Security, Find Device, CorePatch, System Tweaks)
│   ├── build.gradle: Library plugin, DexKit, Miuix Compose
│   └── src/main: SecurityHooks, FindDeviceHooks, GoogleMapLayer, ExtendUnlockHooks, CorePatchHooks
├── xnotify (Cross-device Notification Synchronization & Quick Reply)
│   ├── build.gradle: Library plugin
│   └── src/main: XNotifyModule, ReplyHooks, AppCatalog, IconServer, ReceiveScreenBinding
└── module (Systemless Magisk / KernelSU Root Overlay)
    ├── module.prop: id=xapps, v1.0.6
    ├── customize.sh: Module installer (Audit: hardcoded API 35 check)
    ├── boot-completed.sh: Power key assignment, AA role, Google permissions
    ├── grant-google.sh: Automatic appops and runtime permission grants
    ├── prepare-audio.sh / patch-audio.awk: ODM sound trigger configuration
    └── system/product/: Permissions XMLs, sysconfigs, priv-app stubs, and calendar sync APK
```

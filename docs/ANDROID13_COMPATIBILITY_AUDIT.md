# ANDROID 13 & HYPEROS 1.0 COMPATIBILITY AUDIT

**Project:** XApps Android 13 Compatibility Port  
**Target Device:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Target Platform:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`) — Android 13 / API 33  
**Audit Purpose:** Deep technical analysis of every framework hook, restricted API, OS divergence, and packaging constraint.  

---

## 1. Android Version Divergence: API 34/35/36 vs API 33

Upstream XApps was authored targeting Android 15 (API 35) and Android 16 (API 36). The following framework APIs exist only in newer Android releases and were audited for their behavior on Android 13 (API 33):

### 1.1 Credential Manager System Service
- **Source File:** `xgoogle/src/main/java/io/github/leekin2/xgoogle/PasskeyHooks.java`
- **Class / Method:** `com.android.server.credentials.RequestSession#mHybridService`, `android.credentials.selection.IntentFactory`
- **Android API Level:** Android 14 (API 34)
- **Android 13 Analysis:**
  - In Android 13, CredentialManager does not exist in `system_server`.
  - Without an API guard, reflecting on `Class.forName("com.android.server.credentials.RequestSession")` throws `ClassNotFoundException`, generating warning logs on every boot.
- **Port Requirement:** Add `if (android.os.Build.VERSION.SDK_INT < 34) return;` guard at the entry of `hookSystem()`.

### 1.2 Screen Recording & Capture Observers
- **Source File:** `xsecurity/src/main/java/io/github/leekin2/xsecurity/FlagSecureHooks.java`
- **Class / Method:** 
  - `WindowManagerService.registerScreenRecordingCallback(IScreenRecordingCallback)` (API 35)
  - `ActivityTaskManagerService.registerScreenCaptureObserver(IBinder, IScreenCaptureObserver)` (API 34)
- **Android 13 Analysis:**
  - Neither recording callback nor screenshot observer exists in Android 13 AOSP or HyperOS 1.0.
- **Upstream Handling:**
  - Upstream already contains defensive version branching:
    ```java
    if (Build.VERSION.SDK_INT >= 35) step("screen recording detection", this::hookRecordingDetection);
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        step("screenshot detection", this::hookScreenshotDetection);
        step("HyperOS notAllowCaptureDisplay", this::hookHyperOS);
    }
    ```
- **Port Assessment:** **Compatible as-is**. Evaluates cleanly to false on API 33 without errors.

### 1.3 Virtual Display Control
- **Source File:** `xsecurity/src/main/java/io/github/leekin2/xsecurity/FlagSecureHooks.java`
- **Class / Method:** `DisplayControl.createDisplay` / `createVirtualDisplay` vs `SurfaceControl.createDisplay`
- **Android 13 Analysis:**
  - `com.android.server.display.DisplayControl` was separated from `SurfaceControl` in Android 14.
  - Upstream checks `Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE` and falls back to `SurfaceControl.class` with method name `"createDisplay"`.
- **Port Assessment:** **Compatible as-is**. Fallback path correctly handles Android 13.

### 1.4 Contextual Search Manager Service
- **Source File:** `xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/migration/ContextualSearchHooks.kt`
- **Class / Method:** `com.android.server.contextualsearch.ContextualSearchManagerService`
- **Android 13 Analysis:**
  - Introduced in Android 14/15 for native Circle to Search framework routing. Absent on Android 13.
- **Upstream Handling:**
  - Wrapped in `findClassIfExists("com.android.server.contextualsearch.ContextualSearchManagerService", classLoader)?.let { ... }`.
  - Evaluates to `null` on Android 13.
- **Port Assessment:** **Compatible via fallback**. Alternative trigger via `CircleTileService` quick settings tile provides direct access.

---

## 2. Hidden & Restricted Android API Audit

| Source File | Target Class & Method | API Restriction Type | Behavior on Android 13 (HyperOS 1.0) |
|---|---|---|---|
| `FlagSecureHooks.java` | `com.android.server.wm.WindowState#isSecureLocked` | Hidden framework method | Present in `system_server`. Intercepted by LSPosed without restrictions. |
| `FlagSecureHooks.java` | `android.window.ScreenCaptureInternal` / `ScreenCapture` | Hidden internal surface capture | Multi-catch fallback handles `ScreenCaptureInternal`, `ScreenCapture`, and `SurfaceControl`. |
| `LocationHooks.java` | `com.android.server.servicewatcher.CurrentUserServiceSupplier#createFromConfig` | Hidden location provider resolver | Present in Android 13 `system_server`. Safely intercepted. |
| `SignalModelHooks.java` | `com.android.server.soundtrigger.SoundTriggerHelper#startKeyphraseRecognition` | Hidden sound trigger service method | Present in Android 13 audio framework. Signature verified. |
| `CorePatchHooks.java` | `com.android.server.pm.PackageManagerServiceUtils#checkDowngrade` | Package manager internal check | Present in Android 13. Disables downgrade block safely. |
| `CorePatchHooks.java` | `com.android.server.pm.PackageManagerServiceUtils#verifySignatures` | Package manager internal check | Present in Android 13. Disables APK signature verification mismatch. |
| `ApkIntegrityHooks.java` | `android.util.apk.ApkSignatureVerifier$SigningDetailsWithDigests` | Package parse internal constructor | Introduced in Android 13 (API 33). Fully functional on `thyme`. |
| `DisplayPolicyHooks.java` | `com.android.server.display.mode.VotesStorage#updateVote` | Display manager internal mode vote | Present in Android 13. Bypasses 60Hz limit in battery saver. |
| `DarkModeHooks.java` | `com.android.server.ForceDarkAppListManager#getDarkModeAppList` | MIUI/HyperOS force dark manager | Present in HyperOS 1.0. Builds complete dark mode list. |

---

## 3. SystemUI & Keyguard Hooks Audit

### 3.1 Status Bar Clock Seconds
- **Source File:** `xsecurity/src/main/java/io/github/leekin2/xsecurity/ClockSecondsHooks.java`
- **Class / Method:** `com.android.systemui.statusbar.views.MiuiClock#updateTime`
- **Evidence:** `MiuiClock` inherits from `TextView` and contains `mMiuiStatusBarClockController` across MIUI 12, MIUI 14, and HyperOS 1.0.
- **Android 13 Compatibility:** Fully compatible.

### 3.2 Extend Unlock (Smart Lock) Trust State
- **Source File:** `xsecurity/src/main/java/io/github/leekin2/xsecurity/ExtendUnlockHooks.java`
- **Class / Method:** `com.android.keyguard.KeyguardUpdateMonitor#start`, `android.app.trust.TrustManager#registerTrustListener`
- **Evidence:** In HyperOS 1.0 China ROM, `KeyguardUpdateMonitor` implements `TrustManager.TrustListener` but the registration call is omitted in OEM firmware. The hook invokes `registerTrustListener(this)` on start.
- **Android 13 Compatibility:** Fully compatible.

### 3.3 Status Bar IMS (VoLTE / VoNR) Icons
- **Source File:** `xsecurity/src/main/java/io/github/leekin2/xsecurity/ImsIconHooks.java`
- **Class / Method:** `com.android.systemui.MiuiOperatorCustomizedPolicy#getMiuiOperatorConfig`
- **Evidence:** Global drawables (`stat_sys_signal_volte`, `stat_sys_signal_vonr`) exist inside `com.android.systemui` APK on HyperOS 1.0 China, gated by `miui.os.Build.IS_INTERNATIONAL_BUILD`.
- **Android 13 Compatibility:** Fully compatible.

### 3.4 Keypad Scramble (PIN Randomization)
- **Source File:** `xsecurity/src/main/java/io/github/leekin2/xsecurity/LockscreenPinHooks.java`
- **Class / Method:** `com.android.keyguard.KeyguardPINView#onFinishInflate`, `startAppearAnimation`
- **Evidence:** `KeyguardPINView` and `NumPadKey` layout structures are identical in Android 13 AOSP and HyperOS 1.0. Views are swapped purely visually without touching authentication logic.
- **Android 13 Compatibility:** Fully compatible.

---

## 4. Power Button & Navigation Gesture Hooks Audit

### 4.1 Power Button Long Press Routing
- **Source File:** `xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/migration/PowerKeyAssistantHooks.kt`
- **Classes Inspected:**
  1. `com.android.server.policy.MiuiSingleKeyRule` (Present on Android 13 HyperOS 1.0)
  2. `com.android.server.policy.MiuiPhoneWindowManager` (Legacy MIUI 13/14 fallback)
  3. `com.android.server.input.shortcut.singlekeyrule.PowerKeyRule` (HyperOS 2.0 / Android 15 path)
  4. `com.android.server.policy.singlekeyrule.PowerKeyRule` (HyperOS 1.0 Android 13 path)
- **Finding:** Upstream strictly assumed `com.android.server.input.shortcut.singlekeyrule.PowerKeyRule`. On Android 13 HyperOS 1.0, single-key rules are often under `com.android.server.policy.*`.
- **Port Enhancement:** Implemented resilient multi-candidate class lookup and direct hook on `MiuiSingleKeyRule.getFunction(String)`.

### 4.2 Navigation Gesture Interception (XiaoAI Routing)
- **Source File:** `xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/migration/XiaoAiNavRedirectHooks.kt`
- **Classes Inspected:** `com.xiaomi.voiceassistant.VoiceService#onStartCommand`, `ActivityManagerService.startService`
- **Finding:** Intercepts `Intent.ACTION_ASSIST` with trigger types (`NavLongPress`, `NavDoubleClick`, `SideSlideHold`) originating from `MiuiHome`.
- **Android 13 Compatibility:** Fully compatible. Haptic feedback utilizes `VibratorManager` (API 31+) and `VibrationAttributes.USAGE_HARDWARE_FEEDBACK` (API 33+).

---

## 5. Notification Sync & Interconnectivity Audit

### 5.1 Cross-Device Notification Forwarding
- **Source File:** `xnotify/src/main/java/io/github/leekin2/xnotify/XNotifyModule.java`
- **Target Process:** `com.milink.service` (MiLink / Interconnectivity)
- **Classes Hooked:**
  - `com.xiaomi.dist.notification.listener.handle.NotificationHandler#isDeviceSupported`
  - `com.xiaomi.dist.notification.listener.handle.NotificationBuilder#buildNotificationMessage`
  - `com.xiaomi.dist.notification.discover.LyraDiscover`
- **Android 13 Compatibility:** Fully compatible. Broadcast receiver registration correctly passes `Context.RECEIVER_EXPORTED` (API 33).

### 5.2 Xiaomi Quick Reply Box
- **Source File:** `xnotify/src/main/java/io/github/leekin2/xnotify/ReplyHooks.java`
- **Target Process:** `com.android.systemui`
- **Classes Hooked:** SystemUI notification inline reply view (`RemoteInputView`).
- **Android 13 Compatibility:** Fully compatible.

---

## 6. Permissions, Packaging & Component Export Audit

### 6.1 Package Visibility (`<queries>`)
- Android 11+ enforces package visibility restrictions.
- `app/src/main/AndroidManifest.xml` declares explicit `<queries>` for:
  - `io.github.leekin2.xgoogle`, `io.github.leekin2.xsecurity`, `io.github.leekin2.xnotify`.
- `xgoogle/src/main/AndroidManifest.xml` declares queries for Google Search Box, GMS, Settings, Camera, VoiceAssist, SecurityCore, etc.
- `xsecurity/src/main/AndroidManifest.xml` declares queries for SecurityCenter, PowerKeeper, Joyose, FindDevice, etc.
- **Port Assessment:** Fully compliant with Android 13 package visibility rules.

### 6.2 Exported Components & Intents
- All `<activity>` and `<provider>` tags declare explicit `android:exported="true"` or `"false"` as mandated since Android 12.
- `XposedProvider` authority: `io.github.leekin2.xapps.XposedService` (`android:exported="true"`).

### 6.3 Priv-App Permissions & Sysconfig Layout
- **Location:** `module/system/product/etc/permissions/`
  - `privapp-permissions-xgoogle-androidauto.xml`: Grants privileged permissions to Android Auto.
  - `privapp-permissions-xgoogle-gms-international.xml`: Whitelists Google Play Services privileged permissions.
  - `privapp-permissions-xgoogle-hotword.xml`: Grants sound trigger / hotword permissions.
- **Location:** `module/system/product/etc/sysconfig/`
  - `xgoogle-google.xml`: Disables battery optimization and enables GMS core system config.
- **Android 13 Compliance:** Product partition `/system/product/` structure is fully supported on Android 13.

---

## 7. Xiaomi Framework Target Audit Matrix

| Package / Process | Exists on HyperOS 1.0 China (`thyme`)? | Hook Status & Evidence |
|---|---|---|
| `android` (`system_server`) | **YES** | Core framework. Hooks: CorePatch, DisplayPolicy, DarkMode, Location, SignalModel. |
| `com.android.systemui` | **YES** | HyperOS SystemUI. Hooks: MiuiClock, KeyguardUpdateMonitor, LockscreenPIN, IMS Icons, AssistManager. |
| `com.android.settings` | **YES** | HyperOS Settings. Hooks: DarkMode individual apps, Lock screen shortcuts. |
| `com.miui.securitycenter` | **YES** | Security app. Hooks: Video toolbox, Game Turbo, Battery health, Battery ranking, Screen time. |
| `com.miui.securityadd` | **YES** | Game Turbo plugin. Hooks: Game Center ad blocker. |
| `com.miui.powerkeeper` | **YES** | Thermal & refresh engine. Hooks: High refresh rate lock in battery saver. |
| `com.xiaomi.joyose` | **YES** | Game performance service. Hooks: GPU tuner, thermal cloud config defeat. |
| `com.android.updater` | **YES** | System updater. Hooks: OTA validation bypass, auto update dialog suppression. |
| `com.android.thememanager` | **YES** | Theme engine. Hooks: Third-party theme activation, theme reset prevention. |
| `com.xiaomi.finddevice` | **YES** | Xiaomi cloud tracking. Hooks: Geocoder worldwide address, Google Maps layer. |
| `com.miui.voiceassist` | **YES** | XiaoAI service. Hooks: Nav-handle gesture redirection. |
| `com.milink.service` | **YES** | MiLink Interconnectivity. Hooks: Cross-device notification sharing. |
| `com.google.android.googlequicksearchbox` | **USER INSTALLED** | Google App. Hooks: Google Lens, Live Translate, VoiceInteractionService. |
| `com.google.android.gms` | **SYSTEM / USER** | Google Play Services. Hooks: DroidGuard bypass, Location, Passkey. |
| `com.google.android.apps.walletnfcrel` | **USER INSTALLED** | Google Wallet. Hooks: Preview card unlocks via DexKit. |

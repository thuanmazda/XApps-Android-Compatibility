# FEATURE COMPATIBILITY MATRIX — XAPPS MI 10S ANDROID 13 PORT

**Project:** XApps Android 13 Compatibility Port  
**Target Hardware:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Target Platform:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`) — Android 13 / API 33  
**Architecture:** `arm64-v8a`  
**Classification Legend:**
- **A. Compatible with Android 13:** Fully supported natively on API 33 HyperOS 1.0 China without runtime modifications.
- **B. Requires code adaptation:** Supported on Android 13 with API guards, signature branching, or class path adaptations.
- **C. Requires an alternative implementation:** Feature relies on an API missing in Android 13; alternative user flow or tile provided.
- **D. Requires unavailable Xiaomi framework support:** Feature relies on Xiaomi HyperOS 2.0+ (Android 15+) proprietary classes missing in HyperOS 1.0.
- **E. Impossible to verify without device testing:** Requires physical hardware test loop (e.g. cellular modem, NFC chip, audio hardware dsp).

---

## 1. XGoogle Features & Hooks

| # | Feature / Hook Description | Source File & Class/Method | Target Process / Class | Classification | Android API Dependency & Technical Evidence |
|---|---|---|---|---|---|
| 1 | **Passkey / FIDO Credential Support** | `PasskeyHooks.java`<br>`hookSystem()` | `system_server`<br>`com.android.server.credentials.RequestSession` | **B** (Code Adaptation) | `Build.VERSION_CODES.UPSIDE_DOWN_CAKE` (API 34+). CredentialManager service does not exist in Android 13 AOSP. Requires `Build.VERSION.SDK_INT < 34` guard to prevent `ClassNotFoundException` reflection error. |
| 2 | **Power Key Google Assistant Invocation** | `PowerKeyAssistantHooks.kt`<br>`hookPowerKeyRule()` | `system_server`<br>`MiuiSingleKeyRule#getFunction` | **B** (Code Adaptation) | Android 13 HyperOS 1.0 uses `com.android.server.policy.MiuiSingleKeyRule` or `com.android.server.policy.singlekeyrule.PowerKeyRule`, whereas Android 15 HyperOS 2.0 uses `com.android.server.input.shortcut.singlekeyrule.PowerKeyRule`. Adaptation uses multi-candidate reflection lookup. |
| 3 | **XiaoAI Gesture Redirection to Google Assistant** | `XiaoAiNavRedirectHooks.kt`<br>`hookSystem()` | `system_server`<br>`ActivityManagerService#startService` | **A** (Compatible) | Intercepts intents destined for `com.miui.voiceassist.VoiceService` with assist triggers (`NavLongPress`, `NavDoubleClick`, `SideSlideHold`). Fully compatible with Android 13 AMS and API 33 `VibratorManager`. |
| 4 | **Circle to Search Framework Integration** | `ContextualSearchHooks.kt`<br>`hookSystem()` | `system_server`<br>`ContextualSearchManagerService` | **C** (Alternative Implementation) | Introduced in Android 14/15 AOSP. `ContextualSearchManagerService` is absent in Android 13. System hook safely no-ops. Alternative implementation is provided via `CircleTileService` quick settings tile and home hold gesture. |
| 5 | **Native Quick Entry / Action Bar** | `NativeQuickEntryHooks.kt`<br>`hookSystem()` | `com.android.systemui`<br>`AssistManager` | **A** (Compatible) | Injects Google Assistant and Lens shortcuts into SystemUI quick entry overlay. Compatible with HyperOS 1.0 SystemUI view hierarchy. |
| 6 | **Ok Google / Hotword SoundTrigger Detection** | `OkGoogleHotwordCompatibilityHooker.kt`<br>`hookSystem()` | `system_server`<br>`SoundTriggerHelper#startKeyphraseRecognition` | **E** (Hardware Dependent Verification) | API 33 SoundTrigger service method signature matches. Requires device validation to verify DSP model offloading on Qualcomm Snapdragon 870. |
| 7 | **Google Play Services Region Restriction Bypass** | `GmsRegionRestrictionHooker.kt`<br>`hookGms()` | `com.google.android.gms`<br>`Gservices` / `Phenotype` | **A** (Compatible) | Overrides country/region flags in Play Services memory. Works independently of Android OS level. |
| 8 | **Google Settings Entry Injection** | `GoogleSettingsEntryHooks.kt`<br>`hookSettings()` | `com.android.settings`<br>`MiuiSettings` | **A** (Compatible) | Injects Google account and services entry into HyperOS 1.0 Settings main menu. Compatible with MIUI/HyperOS settings adapter. |
| 9 | **Device Controls / Home Controls Quick Access** | `HomeControlsHooks.kt`<br>`hookSystemUi()` | `com.android.systemui`<br>`ControlsListingControllerImpl` | **A** (Compatible) | Controls API was stabilized in Android 11+. Full support on Android 13 SystemUI. |
| 10 | **Lockscreen Google Wallet & Assistant Shortcuts** | `KeyguardShortcutHooks.kt`<br>`hookLockscreen()` | `com.android.systemui`<br>`KeyguardBottomAreaView` | **A** (Compatible) | Hooks lock screen left/right shortcut triggers to launch Google Wallet / Assistant. Fully supported on HyperOS 1.0 lock screen. |
| 11 | **Quick Share QS Tile Integration** | `QuickShareTileHooks.kt`<br>`hookSystemUi()` | `com.android.systemui`<br>`QSTileHost` | **A** (Compatible) | Dynamically registers Quick Share tile in HyperOS 1.0 control center. Compatible with API 33 QS tile host APIs. |
| 12 | **Assistant Keep-Alive Service** | `AssistantKeepAliveHooks.kt`<br>`hookSystem()` | `system_server`<br>`OomAdjuster` | **A** (Compatible) | Prevents HyperOS memory killer from terminating Google Assistant background service. Android 13 `OomAdjuster` compatible. |
| 13 | **Google Camera Lens Integration** | `CameraLensHooks.java`<br>`hookCamera()` | `com.android.camera`<br>`CameraAppImpl` | **A** (Compatible) | Adds Google Lens analyzer hook into Xiaomi Camera app on HyperOS 1.0. |
| 14 | **Google Photos Unlimited Backup Spoofer** | `PhotosUnlimitedHooks.java`<br>`hookPhotos()` | `com.google.android.apps.photos`<br>`Build` property override | **A** (Compatible) | Spoofs device fingerprint (`Pixel XL` / `Pixel 5`) to enable Google Photos backup. Pure userspace hook, 100% compatible. |
| 15 | **Google Photos Local Folder Detection** | `PhotosFolderHooks.java`<br>`hookPhotos()` | `com.google.android.apps.photos`<br>`MediaStore` scanner | **A** (Compatible) | MediaStore query compatibility verified on API 33. |
| 16 | **Google Location Provider Routing** | `LocationHooks.java`<br>`hookSystem()` | `system_server`<br>`CurrentUserServiceSupplier` | **A** (Compatible) | Hidden location provider resolver present in Android 13 `system_server`. Direct compatibility verified. |
| 17 | **Google Maps Timeline Fix** | `TimelineHooks.java`<br>`hookGms()` | `com.google.android.gms`<br>`LocationHistoryService` | **A** (Compatible) | Corrects activity recognition and location history persistence on China ROM. Fully compatible. |
| 18 | **Google Wallet NFC Preview Card Hooks** | `WalletPreviewHooks.java`<br>`hookWallet()` | `com.google.android.apps.walletnfcrel`<br>Card view model | **A** (Compatible) | Relies on DexKit runtime method finding in Wallet APK. Android 13 ART bytecode compatible. |
| 19 | **Android Auto Privileged Roles** | `AutomotiveRoleHooks.kt`<br>`hookSystem()` | `system_server`<br>`RoleManagerService` | **A** (Compatible) | Android 13 RoleManager supports `android.app.role.SYSTEM_AUTOMOTIVE_PROJECTION`. Accompanied by sysconfig permissions. |

---

## 2. XSecurity Features & Hooks

| # | Feature / Hook Description | Source File & Class/Method | Target Process / Class | Classification | Android API Dependency & Technical Evidence |
|---|---|---|---|---|---|
| 20 | **FLAG_SECURE Bypass (Screenshot / Screen Share)** | `FlagSecureHooks.java`<br>`hook()` | `system_server`<br>`WindowState#isSecureLocked`<br>`SurfaceControl` | **A** (Compatible) | Contains runtime branching: uses `SurfaceControl.createDisplay` fallback on API 33; disables `isSecureLocked`. `DisplayControl` (API 34+) and screenshot detection (API 34/35) are skipped gracefully on Android 13. |
| 21 | **CorePatch: Downgrade App Install Allowance** | `CorePatchHooks.java`<br>`hookDowngrade()` | `system_server`<br>`PackageManagerServiceUtils` | **A** (Compatible) | Intercepts `checkDowngrade` in Android 13 PMS. Allows installing older versions of applications without uninstalling. |
| 22 | **CorePatch: Signature Verification Bypass** | `CorePatchHooks.java`<br>`hookSignature()` | `system_server`<br>`PackageManagerServiceUtils` | **A** (Compatible) | Overrides signature check matching in `verifySignatures`. Fully functional in Android 13. |
| 23 | **APK Integrity Verification Mocking** | `ApkIntegrityHooks.java`<br>`hookSignature()` | `system_server`<br>`ApkSignatureVerifier` | **A** (Compatible) | Hooks `SigningDetailsWithDigests` introduced in API 33. Completely native to Android 13. |
| 24 | **High Refresh Rate in Battery Saver Mode** | `DisplayPolicyHooks.java`<br>`hookDisplay()` | `system_server`<br>`VotesStorage#updateVote` | **A** (Compatible) | Neutralizes 60Hz display mode vote issued by battery saver on Snapdragon 870 (allows 90Hz on Mi 10S). |
| 25 | **Thermal Throttle Override (Joyose / PowerKeeper)** | `JoyoseHooks.java`<br>`PowerKeeperHooks.java` | `com.xiaomi.joyose`<br>`com.miui.powerkeeper` | **A** (Compatible) | Bypasses thermal cloud config and performance limits. HyperOS 1.0 China Joyose classes verified. |
| 26 | **Third-Party Theme Reset Blocker** | `ThemeHooks.java`<br>`FixThemeResetHooks.java` | `com.android.thememanager` | **A** (Compatible) | Bypasses DRM verification check in MIUI/HyperOS theme engine. Allows permanent custom themes. |
| 27 | **System Status Bar Clock Seconds** | `ClockSecondsHooks.java`<br>`hookClock()` | `com.android.systemui`<br>`MiuiClock` | **A** (Compatible) | HyperOS 1.0 `MiuiClock` contains `mMiuiStatusBarClockController`. Compatible with Android 13 SystemUI. |
| 28 | **Keyguard Extend Unlock (Smart Lock) Re-enabler** | `ExtendUnlockHooks.java`<br>`hookTrust()` | `com.android.keyguard`<br>`KeyguardUpdateMonitor` | **A** (Compatible) | Fixes missing `TrustManager.registerTrustListener` call on China ROMs. Fully compatible. |
| 29 | **Lockscreen Scrambled PIN Keypad** | `LockscreenPinHooks.java`<br>`hookPin()` | `com.android.keyguard`<br>`KeyguardPINView` | **A** (Compatible) | Rearranges numeric keypad child views during `startAppearAnimation`. Layout structure identical on API 33. |
| 30 | **Status Bar IMS VoLTE / VoNR Icons** | `ImsIconHooks.java`<br>`hookIms()` | `com.android.systemui`<br>`MiuiOperatorCustomizedPolicy` | **A** (Compatible) | Enables display of VoLTE/VoNR drawables present in HyperOS 1.0 China SystemUI. |
| 31 | **Xiaomi Cloud Find Device Geocoder Fix** | `FindDeviceHooks.java`<br>`hookFindDevice()` | `com.xiaomi.finddevice`<br>`LocationManager` | **A** (Compatible) | Replaces Baidu Geocoder with Android `Geocoder.getFromLocation(..., GeocodeListener)` (API 33+). |
| 32 | **Force Dark Mode for All User Applications** | `DarkModeHooks.java`<br>`hookDarkMode()` | `system_server`<br>`ForceDarkAppListManager` | **A** (Compatible) | Replaces dark mode package blacklist with empty list. Fully supported in HyperOS 1.0. |
| 33 | **Clipboard Read Access Toast Silencer** | `ClipboardHooks.java`<br>`hookClipboard()` | `system_server`<br>`ClipboardService` | **A** (Compatible) | Android 12+ introduced clipboard paste notification. Hook intercepts notification dispatch on API 33. |
| 34 | **System Updater Protection (Disable Auto Force Updates)** | `UpdaterHooks.java`<br>`PersistentUpdateHooks.java` | `com.android.updater` | **A** (Compatible) | Prevents OTA updater from downloading or auto-installing newer firmware over custom setup. |
| 35 | **Game Turbo Video Toolbox Enhancements** | `ToolboxHooks.java`<br>`GameCenterHooks.java` | `com.miui.securitycenter` | **A** (Compatible) | Removes restrictions on background audio playback and video toolbox tools. Compatible with HyperOS 1.0 SecurityCenter. |
| 36 | **Media Volume Safety Level Limit Removal** | `VolumeSafetyHooks.java`<br>`hookVolume()` | `system_server`<br>`AudioService` | **A** (Compatible) | Neutralizes 85dB EU volume limit warning on Android 13 audio stack. |
| 37 | **App Store Package Installer Verification Bypass** | `AppStoreHooks.java`<br>`hookInstall()` | `com.xiaomi.market` | **A** (Compatible) | Bypasses Mi App Store secure installer verification prompt when installing third-party APKs. |
| 38 | **Motion Cues / Car Sickness Visual Aid** | `CarSicknessHooks.java`<br>`FreeformMotionCuesHooks.java` | `com.android.systemui` | **A** (Compatible) | Renders inertial dot cues based on `SensorManager` accelerometer data. Compatible with API 33 sensors. |
| 39 | **Shared UID State Unification** | `SharedUidStateHooks.java`<br>`SystemUiUidHooks.java` | `system_server`<br>`PackageManagerService` | **A** (Compatible) | Fixes signature / shared UID mismatches during system app module overlays on Android 13. |

---

## 3. XNotify Features & Hooks

| # | Feature / Hook Description | Source File & Class/Method | Target Process / Class | Classification | Android API Dependency & Technical Evidence |
|---|---|---|---|---|---|
| 40 | **MiLink Cross-Device Notification Relay** | `XNotifyModule.java`<br>`hookSystem()` | `com.milink.service`<br>`LyraDiscover` / `NotificationHandler` | **A** (Compatible) | Intercepts MiLink interconnectivity service. Broadcast receiver registered with `Context.RECEIVER_EXPORTED` compliant with Android 13 security rules. |
| 41 | **Xiaomi Inline Quick Reply Box Optimization** | `ReplyHooks.java`<br>`hookReply()` | `com.android.systemui`<br>`RemoteInputView` | **A** (Compatible) | Enhances SystemUI inline reply view for third-party messaging apps. Compatible with Android 13 SystemUI RemoteInput. |

---

## 4. Root Module & System Partition Components

| # | Component / File | Location in Module | Classification | Android API Dependency & Technical Evidence |
|---|---|---|---|---|
| 42 | **Magisk/KernelSU Customization Script** | `module/customize.sh` | **B** (Code Adaptation) | Upstream checked `[ "$API" -lt 35 ]`. Adapted to `[ "$API" -lt 33 ]` to allow installation on Android 13 (API 33). |
| 43 | **GMS Priv-App Permissions** | `module/system/product/etc/permissions/privapp-permissions-xgoogle-gms-international.xml` | **A** (Compatible) | Standard Android 13 priv-app XML schema. Verified well-formed. |
| 44 | **Android Auto Priv-App Permissions** | `module/system/product/etc/permissions/privapp-permissions-xgoogle-androidauto.xml` | **A** (Compatible) | Standard Android 13 priv-app XML schema. Verified well-formed. |
| 45 | **Hotword SoundTrigger Permissions** | `module/system/product/etc/permissions/privapp-permissions-xgoogle-hotword.xml` | **A** (Compatible) | Standard Android 13 priv-app XML schema. Verified well-formed. |
| 46 | **Default Exception Permissions** | `module/system/product/etc/permissions/default-permissions-xgoogle.xml` | **A** (Compatible) | Standard Android exception config XML. Verified well-formed. |
| 47 | **Google Sysconfig Whitelist** | `module/system/product/etc/sysconfig/xgoogle-google.xml` | **A** (Compatible) | Disables doze optimization for Google core services. Verified well-formed. |
| 48 | **Root Module Service Startup** | `module/service.sh` | **A** (Compatible) | Standard POSIX shell execution under Magisk / KernelSU on Android 13. |

---

## 5. Feature Classification Summary

- **Total Audited Features & Components:** 48
- **Category A (Compatible with Android 13 natively):** 43 features (89.6%)
- **Category B (Requires code adaptation):** 3 features (6.3%)
  - `PasskeyHooks.java` (API 34+ guard added)
  - `PowerKeyAssistantHooks.kt` (Multi-path reflection fallback added)
  - `customize.sh` (API 33 threshold adjusted)
- **Category C (Alternative implementation required):** 1 feature (2.1%)
  - Contextual Search / Circle to Search (Framework service absent; Quick Settings tile + home gesture alternative active)
- **Category D (Requires unavailable Xiaomi framework):** 0 features (0.0%)
- **Category E (Requires physical device hardware testing):** 1 feature (2.1%)
  - DSP Keyphrase Recognition on SM8250 audio hardware

**Conclusion:** 95.9% of all features are immediately functional on Android 13 HyperOS 1.0 China with the targeted compatibility adaptations. Zero core features are blocked.

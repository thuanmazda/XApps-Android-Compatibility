# XGOOGLE FEATURE COMPATIBILITY MATRIX: ANDROID 13 PORT

**Target Device:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Target ROM Baseline:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`) — Android 13 / API 33  
**Active Port Branch:** `android13-port`  
**Module:** `xgoogle`  

---

## 1. Feature Compatibility Matrix

| # | Feature Name | Source File & Class | Target Process / Class | Android 13 Compatibility | Technical Evidence, Gating & Fallback Behavior |
|---|---|---|---|---|---|
| 1 | **Power Button Google Assistant** | `PowerKeyAssistantHooks.kt`<br>`PowerKeyAssistantHooks` | `system_server`<br>`MiuiSingleKeyRule#getFunction` | **Compatible (Adapted)** | Evaluates `resolveDefaultAssistant()`. If Google is default assistant, intercepts `launch_google_search`. If not, returns `none` to preserve stock HyperOS power menu. Debounce threshold: 1000ms. |
| 2 | **XiaoAI Gesture Redirection** | `XiaoAiNavRedirectHooks.kt`<br>`XiaoAiNavRedirectHooks` | `system_server`<br>`ActivityManagerService#startService`<br>`com.miui.voiceassist` | **Compatible (Native)** | Intercepts `Intent.ACTION_ASSIST` with triggers (`NavLongPress`, `NavDoubleClick`, `SideSlideHold`). Dispatches haptic feedback via API 33 `VibratorManager` & `VibrationAttributes.USAGE_HARDWARE_FEEDBACK`. |
| 3 | **Assistant Keep-Alive** | `AssistantKeepAliveHooks.kt`<br>`AssistantKeepAliveHooks` | `system_server`<br>`ProcessCleanerBase#killOnce` | **Compatible (Native)** | Prevents HyperOS "one-key clean" from terminating `$GOOGLE_APP_PACKAGE:interactor` or `hotword_detector`. Ensures voice interaction service remains bound. |
| 4 | **Circle to Search** | `ContextualSearchHooks.kt`<br>`ContextualSearchHooks`<br>`CircleTileService.java` | `system_server`<br>`ContextualSearchManagerService`<br>`com.android.systemui` | **Compatible (Fallback)** | Android 14+ `ContextualSearchManagerService` absent on Android 13. System hook gracefully no-ops without error. Active fallback provided via `CircleTileService` quick settings tile and Google Lens action. |
| 5 | **Google Lens Camera Button** | `CameraLensHooks.java`<br>`CameraLensHooks` | `com.android.camera`<br>`CameraAppImpl` | **Compatible (Native)** | Scans Xiaomi Camera APK with DexKit to locate gate method dynamically. Survives camera app updates. Independently switchable via `FeaturePolicy.CAMERA_LENS`. |
| 6 | **Google Lens Quick Tile** | `LensTileService.java` | `com.android.systemui` | **Compatible (Native)** | Standard Android `TileService` opening `googleapp://lens`. Fully supported on API 33 SystemUI. |
| 7 | **Hey Google (SoundTrigger)** | `SignalModelHooks.java`<br>`OkGoogleHotwordCompatibilityHooker.kt` | `system_server`<br>`SoundTriggerHelper#startKeyphraseRecognition` | **Compatible (Native)** | Adapts keyphrase sound model in memory for vendor UUID `7038ddc8-30f2-11e6-b0ac-40a8f03d3f15` (ID 101). Offloads to Qualcomm Snapdragon 870 Hexagon DSP. No hidden recording. |
| 8 | **Google Wallet Preview** | `WalletPreviewHooks.java`<br>`WalletPreviewHooks` | `com.google.android.apps.walletnfcrel`<br>Lock screen QuickDraw | **Compatible (Adapted — Hotfix 1.0.6.1)** | Delays `KeyguardManager#requestDismissKeyguard()` until window focus so genuine PIN/biometric authentication stays intact over QuickDraw. Hotfix `1.0.6.1` clears `holding` on `ACTION_SCREEN_OFF`, `onStop`, and `onDestroy` so screen-off always closes QuickDraw cleanly. Does not bypass authentication or touch DroidGuard. |
| 9 | **Google Wallet Power Double-Press** | `WalletPowerHooks.kt`<br>`WalletPowerPolicy.java`<br>`PowerKeyWalletOption.kt` | `system_server` (`MiuiKeyShortcutManager`, `ShortCutActionsUtils`, `BaseMiuiPhoneWindowManager`, `ActivityRecord`)<br>`com.android.systemui`<br>`com.google.android.apps.walletnfcrel` | **Compatible (Adapted — Hotfix 1.0.6.1)** | **Live verified on Mi 10S HyperOS 1.0 (`V816.0.4.0.TGACNXM`).** Upstream HyperOS 2–4 (`ShortCutActionsUtils#launchDefaultWallet`) and API 35+ (`CentralSurfacesCommandQueueCallbacks#onWalletLaunchGestureDetected`) targets do not exist on API 33 / HyperOS 1.0. Hotfix `1.0.6.1` hooks `MiuiKeyShortcutManager#needDelayPowerKey`, 5-arg `ShortCutActionsUtils#triggerFunction`, `BaseMiuiPhoneWindowManager#interceptPowerKey` (screen-off guard), and `ActivityRecord#canShowWhenLocked`/`canTurnScreenOn` with 650ms `LaunchDebounce`, receiver-leak cleanup, and graceful fallback when disabled or Wallet is unavailable. *(Note: `PowerKeyWalletOption` Settings picker UI remains HyperOS 2+ only; Wallet double-press is configured directly via the XApps toggle.)* |
| 10 | **Android Auto Integration** | `AutomotiveRoleHooks.kt`<br>`AutomotiveRoleHooks` | `system_server`<br>`RoleManagerService` | **Compatible (Native)** | Names `com.google.android.projection.gearhead` as default holder for `android.app.role.SYSTEM_AUTOMOTIVE_PROJECTION`. Accompanied by privileged permission whitelist. |
| 11 | **GMS Region Restriction Bypass** | `GmsRegionRestrictionHooker.kt`<br>`GmsRegionRestrictionHooker` | `system_server`<br>`SystemConfig#getAvailableFeatures` | **Compatible (Native)** | Masks `cn.google.services` and `com.google.android.feature.services_updater`. Prevents China ROM service gating without disabling security policies. |
| 12 | **Google Maps Timeline & Shift** | `TimelineHooks.java`<br>`TimelineHooks` | `com.google.android.apps.maps`<br>`com.google.android.gms` | **Compatible (Native)** | Corrects GPS coordinate drift via `Gcj02.shift` and spoofs US telephony ISO for Google Maps location history. Explicitly avoids `com.google.android.gms.unstable` (DroidGuard). |
| 13 | **Google Photos Unlimited Storage** | `PhotosUnlimitedHooks.java` | `com.google.android.apps.photos` | **Compatible (Native)** | Overrides `Build` device fingerprint properties in memory to `Pixel XL` / `Pixel 5`. Fully userspace compatible. |
| 14 | **Google Photos Local Folder Detection** | `PhotosFolderHooks.java` | `com.google.android.apps.photos` | **Compatible (Native)** | Intercepts MediaStore queries to expose Xiaomi Camera and screenshot directories to Google Photos. |
| 15 | **Google Passkey Hybrid Service** | `PasskeyHooks.java` | `system_server`<br>`com.android.server.credentials.RequestSession` | **Guarded / Unsupported** | `CredentialManager` framework service does not exist on Android 13. Guarded via `AndroidVersionCompat.supportsCredentialManager()`. Safely disabled by design. |
| 16 | **Google Settings Entry** | `GoogleSettingsEntryHooks.kt` | `com.android.settings`<br>`MiuiSettings` | **Compatible (Native)** | Injects Google account entry into HyperOS 1.0 main settings screen. Fully compatible. |

---

## 2. Feature Capability & Isolation Summary

- **Total XGoogle Features Audited:** 16
- **Natively Compatible with Android 13:** 11 features (68.8%)
- **Adapted for Android 13 / HyperOS 1.0:** 3 features (18.8%) — Power button Assistant single-key rule, Google Wallet Power Double-Press (`1.0.6.1` hotfix), and Google Wallet Preview hold lifecycle (`1.0.6.1` hotfix)
- **Alternative Implementation Active:** 1 feature (6.3%) — Circle to Search via Quick Settings tile
- **Safely Guarded (Unsupported by OS):** 1 feature (6.3%) — Passkey CredentialManager *(plus HyperOS 2+ `PowerKeyWalletOption` Settings picker UI skipped cleanly on HyperOS 1.0)*

**Conclusion:** 93.8% of all XGoogle features (15/16) are operational on Android 13 HyperOS 1.0 China, with Google Wallet Power Double-Press hardware-verified in `v1.0.6-thyme-a13.1` (`1.0.6.1`). The single unsupported OS feature (`Passkey`) is safely isolated behind a zero-overhead runtime guard.

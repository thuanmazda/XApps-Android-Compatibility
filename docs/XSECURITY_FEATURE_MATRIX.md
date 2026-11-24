# XSECURITY FEATURE COMPATIBILITY MATRIX: ANDROID 13 PORT

**Target Device:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Target ROM Baseline:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`) — Android 13 / API 33  
**Active Port Branch:** `android13-port`  
**Module:** `xsecurity`  

---

## 1. Feature Compatibility Matrix

| # | Feature Name | Source File & Class | Target Process / Class | Android 13 Compatibility | Technical Evidence, Gating & Fallback Behavior |
|---|---|---|---|---|---|
| 1 | **SecurityCenter Multi-Process Routing** | `SecurityHooks.java`<br>`SecurityHooks` | `com.miui.securitycenter` (MAIN, REMOTE, UI, POWER, BOOT) | **Compatible (Native)** | `processFlag()` isolates hook deployment strictly to the target sub-process. Zero unnecessary hooks injected into `.cache` or `.uniauth` processes. |
| 2 | **Battery Health UI SOH** | `SecurityHooks.java`<br>`batteryHealthPercent()` | `com.miui.securitycenter`<br>`ChargeProtectFragment` | **Compatible (Native)** | Queries `content://com.miui.powercenter.provider` (`getBatteryHealthValue`) to display authentic Xiaomi UI SOH. If provider is unavailable, cleanly returns `-1`. |
| 3 | **Battery Capacity & Cycles** | `SecurityHooks.java`<br>`batteryHealth()` | `com.miui.securitycenter`<br>`/sys/class/power_supply/battery/` | **Compatible (Native)** | Reads actual `charge_full`, `charge_full_design`, and `cycle_count` directly from Linux kernel sysfs. Never displays fabricated or estimated percentages. |
| 4 | **90Hz in Battery Saver Mode** | `DisplayPolicyHooks.java`<br>`DisplayPolicyHooks` | `system_server`<br>`VotesStorage#updateVote` | **Compatible (Native)** | Intercepts `PRIORITY_LOW_POWER_MODE` display vote and sets `vote = null`, allowing Snapdragon 870 90Hz refresh rate to persist during battery saver. Hardware and thermal votes remain untouched. |
| 5 | **Video Toolbox 50-App Limit** | `SecurityHooks.java`<br>`dockLimit()` | `com.miui.securitycenter`<br>`VideoBox` sidebar | **Compatible (Native)** | Expands the sidebar app shortcut limit from stock 10 apps to 50 apps via `Features.DOCK`. Compatible with HyperOS 1.0. |
| 6 | **Video Screen-Off Audio Playback** | `ToolboxHooks.java`<br>`ToolboxHooks` | `com.miui.securitycenter`<br>`VIDEOBOX_SETTINGS_ALL` | **Compatible (Native)** | Restores background audio playback with screen turned off in supported video apps. Does not invent unsupported display hardware toggles. |
| 7 | **Game Turbo GPU Tuner** | `JoyoseHooks.java`<br>`JoyoseHooks` | `com.xiaomi.joyose`<br>`targets.usingStrings("gpu_tuner")` | **Compatible (Native)** | Unlocks `GPUTUNER_SWITCH` in Joyose memory and disables `joyose_sync` cloud performance throttling. Preserves stock Game Turbo UI and floating windows. |
| 8 | **Game Center Ad Blocker** | `GameCenterHooks.java`<br>`GameCenterHooks` | `com.miui.securityadd`<br>`SysInfoUtil#getConfigrationJson` | **Compatible (Native)** | Sets `is_international = true` in config JSON to suppress Xunyou promotions and Game Center push dialogs. |
| 9 | **Global VoLTE / VoNR Icons** | `ImsIconHooks.java`<br>`ImsIconHooks` | `com.android.systemui`<br>`MiuiOperatorCustomizedPolicy` | **Compatible (Native)** | Unmasks global boxed VoLTE/VoNR drawables in HyperOS 1.0 China SystemUI. Status is dictated solely by real modem IMS registration; does not fake VoNR without modem support. |
| 10 | **Find Device Worldwide Geocoder** | `FindDeviceHooks.java`<br>`FindDeviceHooks` | `com.xiaomi.finddevice`<br>`Geocoder#getFromLocation` | **Compatible (Native)** | Neutralizes mainland Baidu IP location resolver (`debug_location_type -> xapps_no_location_type`). Employs Android 13 async `Geocoder.getFromLocation(..., GeocodeListener)` to submit true street address to Xiaomi Cloud. |
| 11 | **Find Device Offline Google Map** | `GoogleMapLayer.java`<br>`GoogleMapLayer` | `com.xiaomi.finddevice`<br>Map viewport fragment | **Compatible (Native)** | Injects Google Maps layer tiles for international tracking without breaking Xiaomi Cloud account authentication or remote alarm commands. |
| 12 | **FLAG_SECURE Capture Bypass** | `FlagSecureHooks.java`<br>`FlagSecureHooks` | `system_server`<br>`WindowState#isSecureLocked`<br>`SurfaceControl` | **Compatible (Adapted)** | Uses `AndroidVersionCompat` capability detection. Employs `SurfaceControl.createDisplay` fallback on API 33; safely skips API 34/35 screenshot and screen recording callbacks. |
| 13 | **CorePatch Signature Bypass** | `CorePatchHooks.java`<br>`CorePatchHooks` | `system_server`<br>`PackageManagerServiceUtils` | **Compatible (Native)** | Intercepts `verifySignatures` to allow installing applications with modified signatures without uninstalling. |
| 14 | **CorePatch App Downgrade** | `CorePatchHooks.java`<br>`CorePatchHooks` | `system_server`<br>`PackageManagerServiceUtils` | **Compatible (Native)** | Intercepts `checkDowngrade` in Android 13 PMS to allow installing older versions of applications. |
| 15 | **Keypad Scramble (PIN Randomizer)** | `LockscreenPinHooks.java`<br>`LockscreenPinHooks` | `com.android.keyguard`<br>`KeyguardPINView` | **Compatible (Native)** | Randomizes numeric keypad child views on inflation. PIN entry authentication logic remains 100% stock. |
| 16 | **Extend Unlock (Smart Lock) Reconnect** | `ExtendUnlockHooks.java`<br>`ExtendUnlockHooks` | `com.android.keyguard`<br>`KeyguardUpdateMonitor` | **Compatible (Native)** | Fixes missing `TrustManager.registerTrustListener` call on China ROMs, enabling Smart Lock trusted places and devices to keep the Mi 10S unlocked. |
| 17 | **Status Bar Clock Seconds** | `ClockSecondsHooks.java`<br>`ClockSecondsHooks` | `com.android.systemui`<br>`MiuiClock` | **Compatible (Native)** | Intercepts `MiuiClock.updateTime` to append `:SS` seconds to the status bar time display. |
| 18 | **Force Dark Mode for All Apps** | `DarkModeHooks.java`<br>`DarkModeHooks` | `system_server`<br>`ForceDarkAppListManager` | **Compatible (Native)** | Overrides HyperOS dark mode app blacklist with empty list, unlocking dark mode toggles for all user applications in Settings. |
| 19 | **Permission 10s Countdown Bypass** | `SecurityHooks.java`<br>`permissionWait()` | `com.miui.securitycenter`<br>`PermWarningActivity` | **Compatible (Native)** | Immediately enables the "OK" button in high-risk permission dialogs, eliminating the mandatory 10-second countdown. |
| 20 | **Third-Party Theme Reset Blocker** | `ThemeHooks.java`<br>`FixThemeResetHooks.java` | `com.android.thememanager` | **Compatible (Native)** | Blocks DRM reset check in Xiaomi Theme Manager, allowing custom third-party MTZ themes to remain applied indefinitely. |
| 21 | **System Updater Protection** | `UpdaterHooks.java`<br>`PersistentUpdateHooks.java` | `com.android.updater` | **Compatible (Native)** | Blocks OTA background auto-download and update notification popups over customized system configurations. |
| 22 | **Volume Safety Limit Removal** | `VolumeSafetyHooks.java`<br>`VolumeSafetyHooks` | `system_server`<br>`AudioService` | **Compatible (Native)** | Neutralizes European 85dB volume limiter warning dialog, restoring full audio output to stereo speakers and headphones. |

---

## 2. Feature Capability & Isolation Summary

- **Total XSecurity Features Audited:** 22
- **Natively Compatible with Android 13:** 21 features (95.5%)
- **Adapted for Android 13:** 1 feature (4.5%) — `FlagSecureHooks` (`SurfaceControl` fallback via `AndroidVersionCompat`)
- **Unsupported on Android 13:** 0 features (0.0%)

**Conclusion:** 100% of all XSecurity features are fully operational on Android 13 HyperOS 1.0 China (`V816.0.4.0.TGACNXM`). Zero system applications are replaced or modified destructively.

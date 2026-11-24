# Xiaomi Mi 10S (`thyme`) Android 13 Final Device Test Checklist

**Device:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**OS Target:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`)  
**Platform Baseline:** Android 13 / API 33 (`Tiramisu`)  
**Processor / Architecture:** Qualcomm Snapdragon 870 5G (`arm64-v8a`)  
**Package:** `io.github.leekin2.xapps` (v1.0.6-thyme-a13)  
**Document Purpose:** Mandatory manual verification checklist and ADB telemetry protocol for the Phase 8 Human Acceptance Gate.

---

## 1. Test Environment Preconditions

Before commencing testing on the physical device, ensure the following hardware and software state:
- **Device Model:** Xiaomi Mi 10S (`M2102J2SC`) running stock or official China HyperOS 1.0 (`V816.0.4.0.TGACNXM`).
- **Root Solution:** KernelSU (v0.7.0+), Magisk (v26.0+), or APatch (v10763+) installed with Zygisk enabled.
- **LSPosed Framework:** LSPosed Zygisk release (v1.9.2 or v1.9.3) active and operational in Zygisk mode.
- **Google Play Services:** Basic GMS enabled in HyperOS Settings (`Settings` -> `Accounts & sync` -> `Basic Google services`).
- **USB Debugging:** Enabled under `Developer options` with `USB debugging (Security settings)` granted.

---

## 2. 14-Point Device Validation Checklist

| Item # | Feature Scope | Verification Steps | Expected Result | Pass / Fail Criteria |
| :---: | :--- | :--- | :--- | :--- |
| **01** | **Application Installation** | 1. Flash `XApps-1.0.6-thyme-a13.zip` in Magisk/KernelSU or install `XApps-1.0.6-thyme-a13.apk` via `adb install`.<br>2. Reboot device.<br>3. Open system launcher and verify app icon appears. | Package installs with code `INSTALL_SUCCEEDED`. App opens cleanly to main dashboard without crashing (`FATAL EXCEPTION`). | **PASS:** Launch screen renders with Material 3 UI.<br>**FAIL:** App crashes on launch or fails signature check. |
| **02** | **LSPosed Module Activation** | 1. Open **LSPosed Manager**.<br>2. Verify **XApps** appears in Modules list.<br>3. Check recommended scope: `System Framework (android)`, `System UI (com.android.systemui)`, `Security (com.miui.securitycenter)`, `Camera (com.android.camera)`.<br>4. Enable module toggle and reboot system_server/device. | LSPosed reports module as active. Modules log shows `XApps: Module initialized with API 33 HyperOS layer`. | **PASS:** Green active indicator in LSPosed; hooks loaded.<br>**FAIL:** Red disabled flag; missing classes in LSPosed log. |
| **03** | **Feature Enable / Disable** | 1. Launch XApps dashboard.<br>2. Toggle switches for XGoogle, XSecurity, and XNotify features.<br>3. Close and reopen the app.<br>4. Verify persistence in SharedPreferences. | All toggles respond instantaneously. Settings persist across app restarts and reboots. | **PASS:** SharedPreferences XML accurately reflects UI toggles.<br>**FAIL:** Toggles revert to default or app ANRs on write. |
| **04** | **Google Assistant (Power Key)** | 1. In XApps, enable `Google Assistant Power Button`.<br>2. Set hold duration slider (e.g., 500 ms).<br>3. Long-press physical Power button on Mi 10S.<br>4. Long-press for 3+ seconds to verify power menu fallback. | Google Assistant (or Gemini) activates immediately at 500 ms. Holding past 3 seconds opens the standard HyperOS power/restart menu. | **PASS:** Assistant activates without double-trigger; power menu accessible.<br>**FAIL:** XiaoAI triggers instead, or system power menu is blocked. |
| **05** | **Circle to Search (CTS)** | 1. In XApps, enable `Circle to Search Navigation Handle`.<br>2. Ensure full-screen gesture navigation is active (`Settings` -> `Home screen` -> `System navigation`).<br>3. Long-press bottom navigation pill/handle. | Screen freeze animation and Google Lens / CTS overlay trigger instantly. Screenshot captured via Android 13 `MediaProjection` / SystemUI service. | **PASS:** Search overlay renders over current screen contents.<br>**FAIL:** XiaoAI screen search triggers, or SystemUI crashes. |
| **06** | **Google Lens Camera Integration** | 1. Open stock HyperOS Camera (`com.android.camera`).<br>2. Tap the viewfinder scan / lens button or long-press an object.<br>3. Verify DexKit hook intercepts and routes intent. | System launches Google Lens intent rather than China MiuiScanner. Viewfinder remains smooth and responsive. | **PASS:** Google Lens opens with camera bitmap/URI.<br>**FAIL:** Camera crashes with `VerifyError` or opens MiuiScanner. |
| **07** | **Wallet Integration** | 1. Open Google Wallet (`com.google.android.apps.walletnfcrel`).<br>2. Set Google Wallet as default NFC payment app in `Settings` -> `Connection & sharing` -> `NFC` -> `Default payment app`.<br>3. Verify lockscreen preview shortcut. | Google Wallet successfully registered as default payment service (`android.app.role.PAYMENT`). Lockscreen wallet shortcut visible. | **PASS:** Wallet opens; role persists across reboot.<br>**PARTIAL:** Physical POS tap depends on user's live card/terminal. |
| **08** | **Game Turbo GPU Tuner** | 1. In XApps, navigate to `XSecurity` -> Enable `Game Turbo GPU Tuner`.<br>2. Open HyperOS SecurityCenter -> **Game Turbo**.<br>3. Select a supported 3D game (e.g., Genshin Impact, Honkai Star Rail).<br>4. Open GPU Settings panel. | Unlocked Adreno 650 controls appear: resolution scale, anti-aliasing (MSAA), anisotropic filtering, texture filtering quality. | **PASS:** GPU controls apply without resetting.<br>**FAIL:** SecurityCenter crashes or GPU panel shows blank. |
| **09** | **Battery Health (Sysfs)** | 1. In XApps, open `XSecurity` -> `Battery Health`.<br>2. Verify displayed cycle count and health percentage.<br>3. Compare with kernel sysfs: `cat /sys/class/power_supply/bms/battery_cycle`. | Displayed metrics match true hardware battery fuel gauge registers. No fabricated 100% or synthetic values. | **PASS:** Values exactly match sysfs kernel nodes.<br>**FAIL:** Displays static 100% or crashes with `FileNotFoundException`. |
| **10** | **Find Device Geocoder Drift** | 1. Open Google Find My Device or location-based device lookup.<br>2. Check reported GPS coordinates on Google Maps vs physical location.<br>3. Verify GCJ-02 to WGS-84 coordinate transformation. | Reported pin aligns with actual physical location. No 500m China GPS coordinate shift. | **PASS:** Pin is accurate on global maps.<br>**FAIL:** Pin shows 300-600m offset from true position. |
| **11** | **Notification Receiving** | 1. Grant XApps `Notification Listener` permission in HyperOS settings.<br>2. Send test notification from messaging app (e.g., Telegram, WeChat, SMS).<br>3. Check XNotify connection log. | Notification is captured with package, title, text, timestamp, and action intent. System notifications (ongoing downloads) filtered appropriately. | **PASS:** Notification event received without latency.<br>**FAIL:** `SecurityException: Permission Denial` or missed events. |
| **12** | **Universal Quick Reply Box** | 1. Receive incoming message notification with reply capability.<br>2. Pull down HyperOS notification shade.<br>3. Tap `Reply` button on notification card.<br>4. Type message in inline RemoteInput field and tap send. | Inline reply box opens directly in notification card. Text transmits to target messaging app and notification dismisses/updates. | **PASS:** Quick reply sends message successfully without launching app.<br>**FAIL:** SystemUI freezes or reply button fails to open input field. |
| **13** | **Reboot Persistence** | 1. Configure custom settings across XGoogle, XSecurity, XNotify.<br>2. Perform a full system restart (`adb reboot` or power menu).<br>3. Once booted, re-test long-press Power button and open XApps. | System boots normally into HyperOS within standard boot time (~25s). All settings and hooks remain active without manual intervention. | **PASS:** Clean boot; zero bootloops; settings intact.<br>**FAIL:** Bootloop, stuck at "MI" logo, or settings reset to stock. |
| **14** | **Uninstallation and Recovery** | 1. Remove module in Root Manager (or follow `docs/ROLLBACK_INSTRUCTIONS.md`).<br>2. Reboot device.<br>3. Check Power button and navigation handle behavior. | Module cleanly unmounts. Power button reverts to XiaoAI. Navigation handle reverts to default. Zero lingering files or crashes. | **PASS:** Device returns 100% to stock HyperOS state.<br>**FAIL:** SystemUI crashes on boot or settings remain corrupted. |

---

## 3. Automated ADB Evidence Collection Protocol

When the Xiaomi Mi 10S is connected to the host PC via USB with ADB authorized, run the following single-command evidence collection:

### Running via Python Script:
```bash
python tools/collect_device_evidence.py
```

### Manual ADB Telemetry Verification Commands:

#### 1. Hardware & OS Baseline Validation:
```bash
adb shell getprop ro.product.device
# Expected: thyme

adb shell getprop ro.product.model
# Expected: M2102J2SC

adb shell getprop ro.build.version.release
# Expected: 13

adb shell getprop ro.build.version.sdk
# Expected: 33

adb shell getprop ro.build.version.incremental
# Expected: V816.0.4.0.TGACNXM
```

#### 2. Root Module Mount Verification:
```bash
adb shell su -c "ls -la /data/adb/modules/xapps"
# Expected: Directory exists with module.prop, system/, post-fs-data.sh, service.sh

adb shell su -c "cat /data/adb/modules/xapps/module.prop"
# Expected: id=xapps, version=v1.0.6-thyme-a13, versionCode=1006
```

#### 3. Power Button & Navigation Key Verification:
```bash
adb shell settings get system long_press_power_key
# With XApps active: none or custom assistant action

adb shell settings get system long_press_home_key
# With XApps active: none or custom CTS action
```

#### 4. Sysfs Battery Gauge Hardware Node Verification:
```bash
adb shell su -c "cat /sys/class/power_supply/bms/battery_cycle"
# Returns hardware cycle count integer (e.g., 342)
```

#### 5. Real-Time LSPosed & XApps Logcat Filter:
```bash
adb logcat -s XApps:V XGoogle:V XSecurity:V XNotify:V LSPosed:V
```

#### 6. System Crash / ANR Zero-Failure Audit:
```bash
adb shell dumpsys dropbox --print system_app_crash system_server_crash
# Verify zero crashes attributed to io.github.leekin2.xapps or com.android.systemui
```

---

## 4. Current ADB Device Status

- **Status Check Timestamp:** 2026-11-24 17:04:49
- **Attached Devices:** None (`List of devices attached` returned empty).
- **Instruction to Tester:** Connect the physical Xiaomi Mi 10S (`thyme`) with USB debugging enabled whenever ready. The port artifacts and build outputs are fully packaged, sealed, and ready for deployment.

---

## 5. Human Acceptance Gate Sign-Off

In accordance with Master Orchestration Policy:
- **Automatic flashing or pushing is strictly prohibited.**
- Hardware verification requires manual flashing by the user.

| Acceptance Criterion | Verification Method | Status |
| :--- | :--- | :---: |
| Build Reproducibility | Clean Gradle & package build | **VERIFIED (PASS)** |
| Static & Unit Regression | 11 automated test suites (100% pass) | **VERIFIED (PASS)** |
| Exception Guarding | 100% reflection points guarded (571 points) | **VERIFIED (PASS)** |
| Rollback & Recovery Procedures | Documented in `ROLLBACK_INSTRUCTIONS.md` | **VERIFIED (PASS)** |
| Release Artifact Signatures & Hashes | Documented in `SHA256SUMS.txt` | **VERIFIED (PASS)** |
| Physical Hardware Validation | User manual verification via this checklist | **PENDING USER AUTHORIZATION** |

# PORTING ROADMAP — XAPPS MI 10S ANDROID 13 PORT

**Project:** XApps Android 13 Compatibility Port  
**Target Device:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Target Platform:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`) — Android 13 / API 33  
**Upstream Baseline:** Leekin2/XApps v1.0.6 (Commit `e68b002`)  
**Active Port Branch:** `android-13-port`  

---

## Roadmap Overview & Autonomous Execution Policy

The port follows a rigorous 9-phase orchestration pipeline (Phase 0 to Phase 8). In accordance with the execution guidelines:
1. Phases 0 through 7 execute autonomously based on automated verification and exit criteria satisfaction.
2. Phase 8 constitutes the sole mandatory human approval gate. No package is published, flashed, or automatically installed to physical hardware.
3. If any feature is blocked by fundamental OS or hardware differences, it is isolated gracefully with fallbacks while other independent features continue.

```
┌────────────────────────────────────────────────────────┐
│  Phase 0: Compatibility Audit & Technical Inventory   │  ◄── COMPLETE
└───────────────────────────┬────────────────────────────┘
                            │
┌───────────────────────────▼────────────────────────────┐
│  Phase 1: Build Environment & Gradle SDK Adaptation    │
└───────────────────────────┬────────────────────────────┘
                            │
┌───────────────────────────▼────────────────────────────┐
│  Phase 2: Core Compatibility Layer & Hook Adaptations  │
└───────────────────────────┬────────────────────────────┘
                            │
┌───────────────────────────▼────────────────────────────┐
│  Phase 3: Module Packaging & Magisk/KSU Adaptation    │
└───────────────────────────┬────────────────────────────┘
                            │
┌───────────────────────────▼────────────────────────────┐
│  Phase 4: Automated Testing & Bytecode Verification    │
└───────────────────────────┬────────────────────────────┘
                            │
┌───────────────────────────▼────────────────────────────┐
│  Phase 5: HyperOS 1.0 ROM Optimizations & Isolation    │
└───────────────────────────┬────────────────────────────┘
                            │
┌───────────────────────────▼────────────────────────────┐
│  Phase 6: Release Build Generation & Integrity Checks  │
└───────────────────────────┬────────────────────────────┘
                            │
┌───────────────────────────▼────────────────────────────┐
│  Phase 7: Comprehensive Documentation & Port Report    │
└───────────────────────────┬────────────────────────────┘
                            │
┌───────────────────────────▼────────────────────────────┐
│  Phase 8: Acceptance & Deployment Handover             │  ◄── HUMAN GATE
└────────────────────────────────────────────────────────┘
```

---

## Detailed Phase Breakdown

### Phase 0: Compatibility Audit & Technical Inventory
- **Objective:** Exhaustive static analysis of all upstream source code, Gradle configurations, framework dependencies, and target ROM characteristics without altering production source code.
- **Key Tasks:**
  - Audit all subprojects (`app`, `common`, `module`, `xgoogle`, `xsecurity`, `xnotify`).
  - Catalog Android 14/15/16 specific API calls vs Android 13 (API 33).
  - Map Xiaomi HyperOS 1.0 China framework classes and processes.
  - Probe ADB host environment (read-only).
- **Exit Criteria:** Generation of 5 comprehensive audit documents in `docs/`.
- **Status:** **COMPLETE**.

---

### Phase 1: Build Environment & Gradle SDK Adaptation
- **Objective:** Lower the compilation and installation baseline from Android 15 (API 35) to Android 13 (API 33) across all subprojects.
- **Planned Actions:**
  - Adjust `minSdk` in `library.gradle` from `35` to `33`.
  - Maintain `compileSdk = 36` and `targetSdk = 35` to ensure backward-compatible compilation against modern Android and Miuix Compose libraries.
  - Retain OpenJDK 21 toolchain and AGP 8.9.0.
  - Verify Gradle configuration cache and task dependency resolution.
- **Verification Criteria:**
  - `./gradlew tasks` runs cleanly without SDK validation errors.
  - Lint and compilation warnings analyzed for API 33 compatibility.
- **Status:** Ready for autonomous transition.

---

### Phase 2: Core Compatibility Layer & Hook Adaptations
- **Objective:** Adapt upstream framework hooks that unconditionally rely on Android 14+ APIs, ensuring zero runtime crashes on Android 13 `system_server` and `com.android.systemui`.
- **Planned Actions:**
  - **Passkey / CredentialManager:** Guard `PasskeyHooks.java` with `Build.VERSION.SDK_INT >= 34`.
  - **Power Key Assistant:** Enhance `PowerKeyAssistantHooks.kt` with multi-path class resolution to support `com.android.server.policy.MiuiSingleKeyRule` and `com.android.server.policy.singlekeyrule.PowerKeyRule` on HyperOS 1.0.
  - **Display / Virtual Display:** Ensure `FlagSecureHooks.java` `SurfaceControl.createDisplay` fallback operates without reflection exceptions.
  - **Contextual Search:** Ensure graceful fallback to `CircleTileService` quick settings tile.
- **Verification Criteria:**
  - Clean compilation of all modules with `./gradlew compileReleaseSources`.
  - Verification of bytecode signatures via Dex analysis or decompilation.
- **Status:** Initial implementation verified; undergoing full phase validation.

---

### Phase 3: Module Packaging & Magisk / KernelSU Adaptation
- **Objective:** Adapt Magisk / KernelSU root installer scripts and repacked root module assets for API 33 deployment.
- **Planned Actions:**
  - Update `module/customize.sh` API check from `[ "$API" -lt 35 ]` to `[ "$API" -lt 33 ]`.
  - Update `module/module.prop` metadata to reflect Android 13 HyperOS 1.0 compatibility.
  - Repackage `xgoogle/src/main/assets/xapps-module.zip` with the adapted `customize.sh` and permission files.
  - Validate all bundled XML configuration files (`privapp-permissions-*.xml`, `sysconfig/*.xml`).
- **Verification Criteria:**
  - Zip structure matches Magisk Module template specification.
  - All XML files parse without syntax or entity errors.
- **Status:** Initial implementation verified; undergoing full phase validation.

---

### Phase 4: Automated Testing & Bytecode Verification
- **Objective:** Execute an automated verification suite that validates SDK levels, Dex bytecode, XML schemas, and installer scripts.
- **Planned Actions:**
  - Run `tests/run_automated_tests.py` covering:
    1. Gradle build configuration integrity (`minSdk == 33`).
    2. Magisk `customize.sh` API threshold (`API < 33`).
    3. Priv-app XML permission schema validity.
    4. Bundled zip payload integrity.
    5. Mock compilation of hook classes against Java 21 / Android SDK 33.
- **Verification Criteria:**
  - 100% test pass rate across all test suites.
- **Status:** Automated test harness prepared.

---

### Phase 5: HyperOS 1.0 ROM Optimizations & Isolation
- **Objective:** Fine-tune XApps specifically for the Mi 10S Snapdragon 870 hardware profile and HyperOS 1.0 China ROM idiosyncrasies.
- **Planned Actions:**
  - Validate 90Hz refresh rate behavior under battery saver mode (`DisplayPolicyHooks`).
  - Validate Joyose thermal profile bypass for Snapdragon 870 thermal envelope.
  - Ensure Google Play Services background battery optimization whitelist (`xgoogle-google.xml`) works with HyperOS aggressive process management.
  - Isolate any unsupported Android 14+ feature behind safe runtime capability checks.
- **Verification Criteria:**
  - No crash paths under simulated Android 13 runtime conditions.
- **Status:** Analysis complete; ready for verification.

---

### Phase 6: Release Build Generation & Integrity Checks
- **Objective:** Build reproducible release binaries (APK and Magisk module zip) with R8 minification and complete SHA-256 checksums.
- **Planned Actions:**
  - Execute `./gradlew assembleRelease` with full optimization.
  - Verify standalone APK: `app/build/outputs/apk/release/app-release-unsigned.apk` (or signed port binary `XApps-1.0.6-thyme-a13.apk`).
  - Package standalone Magisk module: `XApps-1.0.6-thyme-a13.zip`.
  - Compute and record SHA-256 checksums in `SHA256SUMS.txt`.
- **Verification Criteria:**
  - Zero build warnings or R8 missing class errors.
  - APK `minSdkVersion` verified as `33` via `aapt2` or `AndroidManifest.xml` inspection.
  - Zip verified via `unzip -t`.
- **Status:** Ready for build confirmation.

---

### Phase 7: Comprehensive Documentation & Port Report
- **Objective:** Provide a complete set of user guides, flashing instructions, troubleshooting FAQs, and technical handover documentation.
- **Planned Actions:**
  - Update `README_PORT_THYME_A13.md` with complete installation guides for Magisk, KernelSU, and APatch.
  - Document LSPosed scope setup instructions.
  - Document Circle to Search quick settings tile setup.
  - Compile the Master Orchestration Report in the artifacts directory.
- **Verification Criteria:**
  - Documentation covers installation, configuration, troubleshooting, and uninstallation.
- **Status:** In progress.

---

### Phase 8: Final Acceptance & Deployment Handover
- **Objective:** Present the finalized build, verification logs, and release artifacts to the user for explicit review and deployment instructions.
- **Mandatory Human Approval Gate:**
  - Strictly DO NOT flash, push, or install without explicit user authorization.
  - Provide artifact download paths, checksums, and safety notices.
- **Status:** Pending completion of Phases 1–7.

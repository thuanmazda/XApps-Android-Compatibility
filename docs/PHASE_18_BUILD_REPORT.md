# PHASE 18 BUILD & RELEASE VALIDATION REPORT: XAPPS 1.0.6.1 (XGOOGLE WALLET HOTFIX)

**Project:** XApps Android 13 Compatibility Port (`XApps-Android-Compatibility`)  
**Branch:** `android13-port`  
**Target Release Tag:** `v1.0.6-thyme-a13.1` (`versionName=1.0.6.1`, `versionCode=147`)  
**Target Device / ROM Baseline:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`), HyperOS 1.0 China (`V816.0.4.0.TGACNXM`), Android 13 (API 33), `arm64-v8a`  
**Release Engineer:** Agent F — Release Engineer (Phase 18)  
**Build Date:** November 30, 2026  
**Status:** **PASS — CLEAN BUILD, PACKAGING, METADATA, INTEGRITY, & 14/14 AUTOMATED TESTS VERIFIED**

---

## 1. Versioning & Asset Synchronization Summary

| File / Asset | Change Applied | Verification Result |
|---|---|---|
| `build.gradle` | Bumped `xappsVersionCode = 147` and `xappsVersionName = '1.0.6.1'` | Verified in compiled Release & Debug `AndroidManifest.xml` |
| `module/module.prop` | Bumped `version=1.0.6.1`, `versionCode=147`; preserved `id=xapps`, `name=XApps`, `author=Leekin`, `description`, `updateJson` | Pure LF line endings verified; zero metadata drift |
| `xgoogle/src/main/assets/xapps-module.zip` | Rebuilt from `module/` (35 entries, `ZIP_DEFLATED` level 9, no `xapps.apk`, `4,722,901` bytes) syncing Phase 9 `customize.sh`, Phase 16 `boot-completed.sh` & `status.sh`, and `module.prop` (`1.0.6.1` / `147`) | Byte-for-byte identical to `module/` and to `assets/xapps-module.zip` embedded inside compiled APK |
| `tools/package_release.py` | Updated artifact filenames to `XApps-1.0.6.1-thyme-a13.{apk,zip}` and `XApps-1.0.6.1-thyme-a13-debug.apk`; added `uninstall.sh`, `module.prop` (`1.0.6.1` / `147`), and `assets/xapps-module.zip` checks | Executed cleanly with exit code `0` |
| `tests/run_automated_tests.py` | Updated `[TEST 2/5]` to verify `XApps-1.0.6.1-thyme-a13.{apk,zip}`, `uninstall.sh`, `module.prop` (`1.0.6.1` / `147`), and `xgoogle/src/main/assets/xapps-module.zip` sync; added cross-platform `resolve_java_tools()` (`JAVA_HOME`/`PATH`/Windows JBR fallback) and `--skip-packaged` pre-build CI flag | 14/14 suites PASS (full & `--skip-packaged`) |
| `.github/workflows/ci.yml` & `release.yml` | Aligned artifact names (`XApps-1.0.6.1-thyme-a13.*`), `build-tools;36.0.0` + `platforms;android-36`/`37`, pre-build `--skip-packaged` & post-package full test runs, `:app:assembleMi10sAndroid13Debug`, and made `release.yml` `workflow_dispatch`-only (preventing tag push from overwriting locally signed releases) with `release_title` default `XApps — XGoogle Wallet Hotfix` | Validated workflow alignment & YAML syntax |

---

## 2. Clean Gradle Build Output

**Command:**
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew clean :app:assembleMi10sAndroid13Release :app:assembleMi10sAndroid13Debug
```

**Observed Output Summary:**
- Cleaned all 5 subprojects (`:app:clean`, `:common:clean`, `:xgoogle:clean`, `:xnotify:clean`, `:xsecurity:clean`).
- Executed full release pipeline including Kotlin/Java compilation, `:app:minifyMi10sAndroid13ReleaseWithR8`, resource shrinking, `:app:lintVitalAnalyzeMi10sAndroid13Release`, `:app:lintVitalMi10sAndroid13Release`, and `:app:packageMi10sAndroid13Release`.
- Executed full debug pipeline through `:app:packageMi10sAndroid13Debug` and `:app:assembleMi10sAndroid13Debug`.
- **Result:** **`BUILD SUCCESSFUL in 6m 55s`** (`323 actionable tasks: 305 executed, 18 up-to-date`, exit code `0`).

---

## 3. Release Packaging & Artifact Checksums

**Command:**
```powershell
python tools/package_release.py
```

**Generated Artifacts (`SHA256SUMS.txt`):**

| Artifact | Type | Exact Size (Bytes) | SHA-256 Checksum |
|---|---|---|---|
| **`XApps-1.0.6.1-thyme-a13.apk`** | Release APK (R8-minified) | `9,085,880` (~8.66 MiB) | `276CE02122B22B1D701913C0483B8936FDF0FFC81272364F1BA45EB86A4994B6` |
| **`XApps-1.0.6.1-thyme-a13-debug.apk`** | Diagnostic Debug APK | `76,348,336` (~72.81 MiB) | `7A188E86490DE0569836968E713D5B80E1E116F0FAA37353B037D2C9C3488C51` |
| **`XApps-1.0.6.1-thyme-a13.zip`** | Root Module ZIP (Magisk/KSU/APatch) | `11,333,889` (~10.81 MiB) | `348EE7916E25F2D0660A13E4D82571EF066199A0D0EC839C761A6509DF6D9E0F` |
| **`SHA256SUMS.txt`** | Checksum Manifest | `288` | `438450F7EB05A54975240C6B74788BD5F5AF7E11A8C96C27526BC78AC71672AC` |

```text
276CE02122B22B1D701913C0483B8936FDF0FFC81272364F1BA45EB86A4994B6  XApps-1.0.6.1-thyme-a13.apk
7A188E86490DE0569836968E713D5B80E1E116F0FAA37353B037D2C9C3488C51  XApps-1.0.6.1-thyme-a13-debug.apk
348EE7916E25F2D0660A13E4D82571EF066199A0D0EC839C761A6509DF6D9E0F  XApps-1.0.6.1-thyme-a13.zip
```

---

## 4. Package Metadata, Integrity, Signing & Security Validation

All checks executed directly against the packaged artifacts using Android Build Tools `36.0.0` (`aapt2`, `apksigner`) and Python archive inspection:

| Check | Target | Verified Evidence | Status |
|---|---|---|---|
| **Package ID** | Release & Debug APK | `package="io.github.leekin2.xapps"` (preserved intact) | **PASS** |
| **Version Metadata** | Release & Debug APK | `versionCode=147`, `versionName="1.0.6.1"` | **PASS** |
| **SDK Bounds** | Release & Debug APK | `minSdkVersion=33`, `targetSdkVersion=36`, `compileSdkVersion=37` | **PASS** |
| **Native ABI** | Release & Debug APK | `arm64-v8a` only (`lib/arm64-v8a/libdexkit.so`, `lib/arm64-v8a/libandroidx.graphics.path.so`) | **PASS** |
| **Debug Flag Hygiene** | Release APK | `android:debuggable` **ABSENT** (`application-debuggable` not present in `aapt2 dump badging` / `xmltree`) | **PASS** |
| **Debug Flag Hygiene** | Debug APK | `android:debuggable=true` present as expected | **PASS** |
| **R8 DEX Packaging** | Release APK | Single minified `classes.dex`; `META-INF/xposed/module.prop` (`minApiVersion=102`, `targetApiVersion=102`, `exceptionMode=protective`) & `java_init.list` (`io.github.leekin2.xapps.XAppsModule`) intact | **PASS** |
| **Bundled Companion Asset** | Release APK | `assets/xapps-module.zip` (`4,722,901` B, 35 entries, `version=1.0.6.1`, `versionCode=147`) byte-identical to `xgoogle/src/main/assets/xapps-module.zip` and `module/` | **PASS** |
| **Root Module ZIP Layout** | `XApps-1.0.6.1-thyme-a13.zip` | `testzip() == None`; 36 entries (`module/` 35 files + byte-identical `xapps.apk`); `customize.sh` (API 33 gate + HyperOS pruning), `boot-completed.sh` (SDK >= 34 guard), `status.sh` (`su -v` APatch), `uninstall.sh` (rollback intact), `module.prop` (`id=xapps`, `version=1.0.6.1`, `versionCode=147`) | **PASS** |
| **APK Signature Scheme** | Release & Debug APK | `apksigner verify`: **Verifies** (APK Signature Scheme v2); Signer #1 SHA-256 `eafa44fca6d0fe51d5ae13c76d33f40b54dadc30ae4eb6e403befe96e64a8391` — **100% match** with `v1.0.6-thyme-a13` for safe in-place upgrade (`adb install -r`) | **PASS** |
| **Secrets / Keys Hygiene** | Workspace & All 3 Archives | 0 `.keystore`/`.jks`/`.pem`/`.key`/`.p12`/`.pk8`/`secrets.properties` files; 0 token/private-key matches across repo and archives | **PASS** |
| **License & Attribution** | Repository Root | `LICENSE` (AGPL-3.0), `NOTICE` (updated per AGPL-3.0 Section 5), `CREDITS.md` preserved intact with `@Leekin2` & `@thuanmazda` attribution | **PASS** |

---

## 5. Automated Test Verification Post-Packaging

**Command:**
```powershell
python tests/run_automated_tests.py
```

**Result (`Command exited with code 0`):**
- `[TEST 1/5]` XML permissions & sysconfig validation (10 files): **PASS**
- `[TEST 2/5]` Release ZIP (`XApps-1.0.6.1-thyme-a13.zip`), bundled `xapps-module.zip` sync, & Release APK (`XApps-1.0.6.1-thyme-a13.apk`) integrity: **PASS**
- `[TEST 3/5]` `ReceiveScreenBindingTest`: **PASS**
- `[TEST 4/5]` Coordinate Transforms (`Gcj02` & `WgsRegions`): **PASS**
- `[TEST 5/5]` Shell Script Syntax & Permissions (12 scripts): **PASS**
- `[TEST 6/7]` Android 13 SDK gates & Passkey runtime guards: **PASS**
- `[TEST 7/7]` Phase 2 `HookValidationTest`: **PASS**
- `[TEST 8/8]` Phase 3 `XGoogleFeatureTest` (7/7) + Phase 16 `WalletPowerHotfixTest` (9/9): **PASS**
- `[TEST 9/10]` Phase 4 `XSecurityFeatureTest`: **PASS**
- `[TEST 10/10]` Phase 5 `XNotifyFeatureTest`: **PASS**
- `[TEST 11/11]` Phase 7 Static, Crash, & Regression Audit: **PASS**
- `[TEST 12/13]` Phase 9 Root Module Integrity & Security Audit: **PASS**
- `[TEST 13/14]` Phase 10 Multi-ROM Compatibility Architecture Tests: **PASS**
- `[TEST 14/14]` Phase 11 Cross-Version Compatibility Testing: **PASS**
- **Summary:** **`ALL TESTS PASSED SUCCESSFULLY.`** (14/14 suites, 100% pass rate)

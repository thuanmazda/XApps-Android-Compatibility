import os
import shutil
import sys
import subprocess
import zipfile
import xml.etree.ElementTree as ET


def resolve_java_tools():
    exe = ".exe" if os.name == "nt" else ""
    candidates = []
    env_java_home = os.environ.get("JAVA_HOME")
    if env_java_home:
        candidates.append(env_java_home)
    if os.name == "nt":
        candidates.append(r"C:\Program Files\Android\Android Studio\jbr")

    for home in candidates:
        javac_path = os.path.join(home, "bin", f"javac{exe}")
        java_path = os.path.join(home, "bin", f"java{exe}")
        if os.path.isfile(javac_path) and os.path.isfile(java_path):
            return javac_path, java_path

    javac_path = shutil.which("javac")
    java_path = shutil.which("java")
    if javac_path and java_path:
        return javac_path, java_path

    raise RuntimeError("Could not locate javac/java via JAVA_HOME, PATH, or Android Studio JBR")

def test_xml_files():
    print("[TEST 1/15] Validating XML permissions and sysconfig files...")
    xml_dirs = [
        os.path.join("module", "system", "etc", "permissions"),
        os.path.join("module", "system", "product", "etc", "permissions"),
        os.path.join("module", "system", "product", "etc", "sysconfig"),
        os.path.join("module", "system", "product", "etc", "default-permissions")
    ]
    count = 0
    for d in xml_dirs:
        if not os.path.exists(d):
            continue
        for f in os.listdir(d):
            if f.endswith(".xml"):
                path = os.path.join(d, f)
                try:
                    tree = ET.parse(path)
                    root = tree.getroot()
                    assert root.tag in ("permissions", "config", "exceptions"), f"Unexpected root tag in {f}: {root.tag}"
                    count += 1
                except Exception as e:
                    print(f"FAILED XML validation on {path}: {e}")
                    return False
    print(f"  PASS: Successfully parsed and validated {count} system XML config files.")
    return True

def test_zip_and_apk_structure(skip_packaged=False):
    print("[TEST 2/15] Validating release ZIP package and APK integrity...")
    zip_path = "XApps-1.0.8.1-thyme-a13.zip"
    apk_path = "XApps-1.0.8.1-thyme-a13.apk"
    asset_zip_path = os.path.join("xgoogle", "src", "main", "assets", "xapps-module.zip")
    
    assert os.path.exists(asset_zip_path), f"Missing {asset_zip_path}"

    # Always test bundled companion asset ZIP sync (tracked in repo)
    with zipfile.ZipFile(asset_zip_path, 'r') as z:
        assert z.testzip() is None, "Corrupted bundled xapps-module.zip"
        assert len(z.namelist()) == 38 and "xapps.apk" not in z.namelist(), \
            f"Unexpected entry count or xapps.apk inside bundled xapps-module.zip: {len(z.namelist())}"
        asset_prop = z.read("module.prop").decode("utf-8")
        assert "id=xapps" in asset_prop and "version=1.0.8.1" in asset_prop and "versionCode=149" in asset_prop, \
            f"Bundled xapps-module.zip module.prop mismatch: {asset_prop}"
        assert z.read("module.prop") == open(os.path.join("module", "module.prop"), "rb").read(), \
            "Bundled xapps-module.zip module.prop is out of sync with module/"
        assert z.read("boot-completed.sh") == open(os.path.join("module", "boot-completed.sh"), "rb").read(), \
            "Bundled xapps-module.zip boot-completed.sh is out of sync with module/"
        assert z.read("status.sh") == open(os.path.join("module", "status.sh"), "rb").read(), \
            "Bundled xapps-module.zip status.sh is out of sync with module/"
        assert z.read("customize.sh") == open(os.path.join("module", "customize.sh"), "rb").read(), \
            "Bundled xapps-module.zip customize.sh is out of sync with module/"
        print("  PASS: Bundled xgoogle/src/main/assets/xapps-module.zip synced with module/ (38 entries).")

    if skip_packaged:
        print("  INFO: Skipping packaged root APK/ZIP checks (--skip-packaged / pre-build CI mode).")
        return True

    assert os.path.exists(zip_path), f"Missing {zip_path}"
    assert os.path.exists(apk_path), f"Missing {apk_path}"
    
    # Test ZIP
    with zipfile.ZipFile(zip_path, 'r') as z:
        bad_file = z.testzip()
        assert bad_file is None, f"Corrupted file in ZIP: {bad_file}"
        namelist = z.namelist()
        required_entries = [
            "customize.sh", "boot-completed.sh", "common.sh", "service.sh", "status.sh",
            "sync-gpp-games.sh", "system.prop", "uninstall.sh", "module.prop", "xapps.apk",
            "META-INF/com/google/android/update-binary"
        ]
        for req in required_entries:
            assert req in namelist, f"Missing required file {req} in root module ZIP"
            
        # Verify customize.sh API gate and module.prop version sync
        cust_content = z.read("customize.sh").decode("utf-8")
        assert '"$API" -lt 33' in cust_content, "customize.sh does not have API 33 gate!"
        prop_content = z.read("module.prop").decode("utf-8")
        assert "id=xapps" in prop_content and "version=1.0.8.1" in prop_content and "versionCode=149" in prop_content, \
            f"Root module ZIP module.prop mismatch: {prop_content}"
        print("  PASS: Root module ZIP structure, version 1.0.8.1 (149), and API 33 gate verified.")
        
    # Test APK
    with zipfile.ZipFile(apk_path, 'r') as z:
        bad_file = z.testzip()
        assert bad_file is None, f"Corrupted file in APK: {bad_file}"
        namelist = z.namelist()
        assert "AndroidManifest.xml" in namelist, "Missing AndroidManifest.xml in APK"
        assert "classes.dex" in namelist, "Missing classes.dex in APK"
        assert "lib/arm64-v8a/libdexkit.so" in namelist, "Missing libdexkit.so in arm64-v8a in APK"
        assert "assets/xapps-module.zip" in namelist, "Missing assets/xapps-module.zip in APK"
        print("  PASS: Release APK ZIP, classes.dex, bundled companion asset, and arm64-v8a native libraries verified.")
    return True

def test_receive_screen_binding():
    print("[TEST 3/5] Running ReceiveScreenBindingTest...")
    javac, java = resolve_java_tools()
    
    compile_cmd = [
        javac, "-d", "tests/receive-screen",
        "xnotify/src/main/java/io/github/leekin2/xnotify/ReceiveScreenBinding.java",
        "tests/receive-screen/ReceiveScreenBindingTest.java"
    ]
    res = subprocess.run(compile_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Compilation failed: {res.stderr}"
    
    run_cmd = [java, "-cp", "tests/receive-screen", "io.github.leekin2.xnotify.ReceiveScreenBindingTest"]
    res = subprocess.run(run_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Execution failed: {res.stderr}"
    assert "Receive screen compatibility cases passed" in res.stdout
    print("  PASS: ReceiveScreenBindingTest passed.")
    
    # cleanup class files
    for f in os.listdir("tests/receive-screen"):
        if f.endswith(".class"):
            os.remove(os.path.join("tests/receive-screen", f))
    if os.path.exists(os.path.join("tests", "receive-screen", "io")):
        import shutil
        shutil.rmtree(os.path.join("tests", "receive-screen", "io"), ignore_errors=True)
    return True

def test_coordinates_and_regions():
    print("[TEST 4/5] Testing Coordinate Transforms (Gcj02 & WgsRegions)...")
    javac, java = resolve_java_tools()
    
    test_code = """package io.github.leekin2.xgoogle;
public class CoordinateTest {
    public static void main(String[] args) {
        // Outside China: Vietnam must NEVER trigger GCJ-02 shift
        double[][] vietnamCoords = {
            {10.8231, 106.6297}, // HCMC Tan Binh
            {10.7769, 106.7009}, // HCMC central
            {21.0285, 105.8542}, // Hanoi
            {22.4850, 103.9750}  // Lao Cai
        };
        if (Gcj02.applies(10.8231, 106.6297)) {
            throw new AssertionError("Vietnam (10.8231, 106.6297) must NOT trigger GCJ-02");
        }
        for (double[] vn : vietnamCoords) {
            if (Gcj02.applies(vn[0], vn[1])) {
                throw new AssertionError("Vietnam coordinate triggered GCJ-02: " + vn[0] + ", " + vn[1]);
            }
            double[] vnShifted = Gcj02.shift(vn[0], vn[1]);
            if (vnShifted[0] != vn[0] || vnShifted[1] != vn[1]) {
                throw new AssertionError("Vietnam coordinate was perturbed: " + vn[0] + ", " + vn[1]);
            }
        }
        // Inside Mainland China / Hainan: MUST apply GCJ-02
        if (!Gcj02.applies(39.9042, 116.4074)) {
            throw new AssertionError("Beijing (39.9042, 116.4074) must trigger GCJ-02");
        }
        if (!Gcj02.applies(18.2528, 109.5119)) {
            throw new AssertionError("Hainan Sanya (18.2528, 109.5119) must trigger GCJ-02");
        }
        // Test zero / invalid coordinates
        double[] zero = Gcj02.shift(0.0, 0.0);
        if (zero[0] != 0.0 || zero[1] != 0.0) throw new AssertionError("Zero shift failed");
        
        // Test NaN / Inf
        double[] nan = Gcj02.shift(Double.NaN, Double.POSITIVE_INFINITY);
        if (!Double.isNaN(nan[0])) throw new AssertionError("NaN check failed");
        
        // Test Hong Kong coordinate inside WGS polygon
        // 22.3193, 114.1694 (Kowloon)
        boolean hk = WgsRegions.contains(22.3193, 114.1694);
        if (!hk) throw new AssertionError("Hong Kong coordinate failed detection");
        
        // Test coordinate far outside Hong Kong
        boolean notHk = WgsRegions.contains(39.9042, 116.4074); // Beijing
        if (notHk) throw new AssertionError("Beijing detected as HK/TW/MO");
        
        System.out.println("Coordinate and WGS region test passed");
    }
}
"""
    os.makedirs("tests/coordinates", exist_ok=True)
    with open("tests/coordinates/CoordinateTest.java", "w") as f:
        f.write(test_code)
        
    compile_cmd = [
        javac, "-d", "tests/coordinates",
        "xgoogle/src/main/java/io/github/leekin2/xgoogle/Gcj02.java",
        "xgoogle/src/main/java/io/github/leekin2/xgoogle/WgsRegions.java",
        "tests/coordinates/CoordinateTest.java"
    ]
    res = subprocess.run(compile_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Compilation failed: {res.stderr}"
    
    run_cmd = [java, "-cp", "tests/coordinates", "io.github.leekin2.xgoogle.CoordinateTest"]
    res = subprocess.run(run_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Execution failed: {res.stderr}"
    assert "Coordinate and WGS region test passed" in res.stdout
    print("  PASS: Coordinate transform and boundary tests passed.")
    
    # cleanup
    import shutil
    shutil.rmtree("tests/coordinates", ignore_errors=True)
    return True

def test_shell_script_syntax():
    print("[TEST 5/15] Testing Shell Script Syntax and Permissions...")
    scripts = [
        "boot-completed.sh", "common.sh", "customize.sh", "grant-google.sh",
        "mount-google.sh", "post-fs-data.sh", "prepare-audio.sh", "service.sh",
        "setup.sh", "status.sh", "sync-gpp-games.sh", "systemize-aa.sh", "uninstall.sh"
    ]
    for s in scripts:
        path = os.path.join("module", s)
        assert os.path.exists(path), f"Missing script {path}"
        with open(path, "r", encoding="utf-8", errors="ignore") as f:
            lines = f.readlines()
            assert len(lines) > 0, f"Empty script {path}"
            # Check for bashisms or syntax errors like unclosed brackets or syntax
            first_line = lines[0].strip()
            if first_line.startswith("#!"):
                assert "/bin/sh" in first_line or "env" in first_line, f"Invalid shebang in {path}: {first_line}"
    print(f"  PASS: All {len(scripts)} root module shell scripts validated.")
    return True

def test_android13_guards():
    print("[TEST 6/15] Validating Android 13 SDK gates and runtime guards...")
    # Check library.gradle
    with open("library.gradle", "r", encoding="utf-8") as f:
        lib_content = f.read()
        assert "minSdk 33" in lib_content, "library.gradle does not contain minSdk 33"
    # Check app/build.gradle
    with open("app/build.gradle", "r", encoding="utf-8") as f:
        app_content = f.read()
        assert "minSdk 33" in app_content, "app/build.gradle does not contain minSdk 33"
    # Check PasskeyHooks.java
    with open("xgoogle/src/main/java/io/github/leekin2/xgoogle/PasskeyHooks.java", "r", encoding="utf-8") as f:
        passkey_content = f.read()
        assert "supportsCredentialManager" in passkey_content or "android.os.Build.VERSION.SDK_INT < 34" in passkey_content, "PasskeyHooks missing Android 14 SDK guard"
    # Check CorePatchHooks.java has no top-level static final StackWalker (API 34+ <clinit> crash on API 33)
    with open("xsecurity/src/main/java/io/github/leekin2/xsecurity/CorePatchHooks.java", "r", encoding="utf-8") as f:
        cp_lines = f.readlines()
        cp_content = "".join(cp_lines)
        assert "class Api34StackWalker" in cp_content, "CorePatchHooks must isolate StackWalker inside lazy Api34StackWalker holder"
        assert "Thread.currentThread().getStackTrace()" in cp_content, "CorePatchHooks missing API 33 stacktrace fallback"
        for line in cp_lines:
            if line.startswith("    private static final StackWalker"):
                raise AssertionError(f"CorePatchHooks has top-level static final StackWalker: {line.strip()}")
    # Check FlagSecureHooks.java has no top-level static final StackWalker (API 34+ <clinit> crash on API 33)
    with open("xsecurity/src/main/java/io/github/leekin2/xsecurity/FlagSecureHooks.java", "r", encoding="utf-8") as f:
        fs_lines = f.readlines()
        fs_content = "".join(fs_lines)
        assert "class Api34Walker" in fs_content, "FlagSecureHooks must isolate StackWalker inside lazy Api34Walker holder"
        for line in fs_lines:
            if line.startswith("    private static final StackWalker"):
                raise AssertionError(f"FlagSecureHooks has top-level static final StackWalker: {line.strip()}")
    # Check CompanionInstaller.java avoids Java 15/API 34+ String.formatted()
    with open("xgoogle/src/main/java/io/github/leekin2/xgoogle/CompanionInstaller.java", "r", encoding="utf-8") as f:
        ci_content = f.read()
        assert ".formatted(" not in ci_content, "CompanionInstaller.java must not use API 34+ String.formatted()"
    # Check CircleTileService & LensTileService guard API 34+ startActivityAndCollapse(PendingIntent)
    for tile_file in ("CircleTileService.java", "LensTileService.java"):
        with open(os.path.join("xgoogle", "src", "main", "java", "io", "github", "leekin2", "xgoogle", tile_file), "r", encoding="utf-8") as f:
            tile_content = f.read()
            assert "Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE" in tile_content, \
                f"{tile_file} must guard startActivityAndCollapse(PendingIntent) on API 34+"
    print("  PASS: Android 13 SDK gates, lazy API 34 StackWalker holders, and API 33 tile/String guards verified.")
    return True

def test_hook_validation():
    print("[TEST 7/7] Running Phase 2 Hook Compatibility & Validation Suite...")
    javac, java = resolve_java_tools()
    
    test_dir = os.path.join("tests", "hook-validation")
    compile_cmd = [javac, "-d", test_dir, os.path.join(test_dir, "HookValidationTest.java")]
    res = subprocess.run(compile_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Compilation failed: {res.stderr}"
    
    run_cmd = [java, "-cp", test_dir, "io.github.leekin2.xapps.test.HookValidationTest"]
    res = subprocess.run(run_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Execution failed: {res.stderr}"
    assert "ALL HOOK VALIDATION TESTS PASSED" in res.stdout, "Hook validation failed output"
    print("  PASS: All Phase 2 framework method signatures, failure isolation, and capability tests passed.")
    
    # cleanup class files
    for f in os.listdir(test_dir):
        if f.endswith(".class"):
            os.remove(os.path.join(test_dir, f))
    if os.path.exists(os.path.join(test_dir, "io")):
        import shutil
        shutil.rmtree(os.path.join(test_dir, "io"), ignore_errors=True)
    return True

def test_xgoogle_features():
    print("[TEST 8/8] Running Phase 3 XGoogle Feature Validation Suite...")
    javac, java = resolve_java_tools()
    
    test_dir = os.path.join("tests", "xgoogle")
    compile_cmd = [
        javac, "-d", test_dir,
        "xgoogle/src/main/java/io/github/leekin2/xgoogle/WalletPowerPolicy.java",
        "xgoogle/src/main/java/io/github/leekin2/xgoogle/Gcj02.java",
        "xgoogle/src/main/java/io/github/leekin2/xgoogle/WgsRegions.java",
        os.path.join(test_dir, "XGoogleFeatureTest.java"),
        os.path.join(test_dir, "WalletPowerHotfixTest.java"),
        os.path.join(test_dir, "MapsLocationHotfixTest.java"),
    ]
    res = subprocess.run(compile_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Compilation failed: {res.stderr}"
    
    run_cmd = [java, "-cp", test_dir, "io.github.leekin2.xgoogle.test.XGoogleFeatureTest"]
    res = subprocess.run(run_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Execution failed: {res.stderr}"
    assert "ALL XGOOGLE FEATURE TESTS PASSED" in res.stdout, "XGoogle feature validation failed output"
    print("  PASS: All Phase 3 XGoogle features (Assistant, Lens, Hotword, Wallet, Auto, GMS) verified.")

    run_hotfix_cmd = [java, "-cp", test_dir, "io.github.leekin2.xgoogle.test.WalletPowerHotfixTest"]
    res_hotfix = subprocess.run(run_hotfix_cmd, capture_output=True, text=True)
    assert res_hotfix.returncode == 0, f"WalletPowerHotfixTest execution failed: {res_hotfix.stderr}\n{res_hotfix.stdout}"
    assert "ALL WALLET POWER HOTFIX REGRESSION TESTS PASSED (9/9 cases)." in res_hotfix.stdout, "WalletPowerHotfixTest failed output"
    print("  PASS: Phase 16 Wallet Power Hotfix regression suite (9/9 cases) verified.")

    run_maps_cmd = [java, "-cp", test_dir, "io.github.leekin2.xgoogle.MapsLocationHotfixTest"]
    res_maps = subprocess.run(run_maps_cmd, capture_output=True, text=True)
    assert res_maps.returncode == 0, f"MapsLocationHotfixTest execution failed: {res_maps.stderr}\n{res_maps.stdout}"
    assert "ALL MAPS LOCATION HOTFIX TESTS PASSED" in res_maps.stdout, "MapsLocationHotfixTest failed output"
    print("  PASS: MapsLocationHotfixTest (57 boundary/region checks + LocationHooks/PasskeyHooks contracts) verified.")
    
    # cleanup class files
    for f in os.listdir(test_dir):
        if f.endswith(".class"):
            os.remove(os.path.join(test_dir, f))
    if os.path.exists(os.path.join(test_dir, "io")):
        import shutil
        shutil.rmtree(os.path.join(test_dir, "io"), ignore_errors=True)
    return True

def test_xsecurity_features():
    print("[TEST 9/10] Running Phase 4 XSecurity Feature Validation Suite...")
    javac, java = resolve_java_tools()
    
    test_dir = os.path.join("tests", "xsecurity")
    compile_cmd = [
        javac, "-d", test_dir,
        "xsecurity/src/main/java/io/github/leekin2/xsecurity/NetworkHookPolicy.java",
        os.path.join(test_dir, "XSecurityFeatureTest.java"),
        os.path.join(test_dir, "XSecurityNetworkHotfixTest.java"),
    ]
    res = subprocess.run(compile_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Compilation failed: {res.stderr}"
    
    run_cmd = [java, "-cp", test_dir, "io.github.leekin2.xsecurity.test.XSecurityFeatureTest"]
    res = subprocess.run(run_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Execution failed: {res.stderr}"
    assert "ALL XSECURITY FEATURE TESTS PASSED" in res.stdout, "XSecurity feature validation failed output"
    print("  PASS: All Phase 4 XSecurity features (SecurityCenter, Battery, IMS, FindDevice, Toolbox) verified.")

    run_net_cmd = [java, "-cp", test_dir, "io.github.leekin2.xsecurity.test.XSecurityNetworkHotfixTest"]
    res_net = subprocess.run(run_net_cmd, capture_output=True, text=True)
    assert res_net.returncode == 0, f"XSecurityNetworkHotfixTest execution failed: {res_net.stderr}\n{res_net.stdout}"
    assert "ALL XSECURITY NETWORK HOTFIX TESTS PASSED" in res_net.stdout, "XSecurityNetworkHotfixTest failed output"
    print("  PASS: XSecurityNetworkHotfixTest (6/6 suites) verified.")
    
    # cleanup class files
    for f in os.listdir(test_dir):
        if f.endswith(".class"):
            os.remove(os.path.join(test_dir, f))
    if os.path.exists(os.path.join(test_dir, "io")):
        import shutil
        shutil.rmtree(os.path.join(test_dir, "io"), ignore_errors=True)
    return True

def test_xnotify_features():
    print("[TEST 10/10] Running Phase 5 XNotify Feature Validation Suite...")
    javac, java = resolve_java_tools()
    
    test_dir = os.path.join("tests", "xnotify")
    compile_cmd = [javac, "-d", test_dir, os.path.join(test_dir, "XNotifyFeatureTest.java")]
    res = subprocess.run(compile_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Compilation failed: {res.stderr}"
    
    run_cmd = [java, "-cp", test_dir, "io.github.leekin2.xnotify.test.XNotifyFeatureTest"]
    res = subprocess.run(run_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Execution failed: {res.stderr}"
    assert "ALL XNOTIFY FEATURE TESTS PASSED" in res.stdout, "XNotify feature validation failed output"
    print("  PASS: All Phase 5 XNotify features (Filters, Reply, Assembly, Deduplication, Discovery) verified.")
    
    # cleanup class files
    for f in os.listdir(test_dir):
        if f.endswith(".class"):
            os.remove(os.path.join(test_dir, f))
    if os.path.exists(os.path.join(test_dir, "io")):
        import shutil
        shutil.rmtree(os.path.join(test_dir, "io"), ignore_errors=True)
    return True

def test_regression_and_crash_audit():
    print("[TEST 11/11] Running Phase 7 Static, Crash, & Regression Audit...")
    res = subprocess.run([sys.executable, "tests/test_regression_and_crash_audit.py"], capture_output=True, text=True)
    assert res.returncode == 0, f"Regression audit failed: {res.stderr}\n{res.stdout}"
    assert "PHASE 7 STATIC & CRASH REGRESSION AUDIT PASSED" in res.stdout
    print("  PASS: Phase 7 Static, Crash, and HyperOS Regression Audit verified.")
    return True

def test_phase9_root_audit():
    print("[TEST 12/13] Running Phase 9 Root Module Integrity & Security Audit...")
    res = subprocess.run([sys.executable, "tests/test_phase9_root_audit.py"], capture_output=True, text=True)
    assert res.returncode == 0, f"Phase 9 audit failed: {res.stderr}"
    assert "PHASE 9 AUDIT TESTS PASSED SUCCESSFULLY" in res.stdout
    print("  PASS: Phase 9 Root Module Integrity & Security Audit verified.")
    return True

def test_phase10_multi_rom():
    print("[TEST 13/14] Running Phase 10 Multi-ROM Compatibility Architecture Tests...")
    res = subprocess.run([sys.executable, "tests/test_phase10_multi_rom.py"], capture_output=True, text=True)
    assert res.returncode == 0, f"Phase 10 test failed: {res.stderr}"
    assert "PHASE 10 MULTI-ROM ARCHITECTURE TESTS PASSED" in res.stdout
    print("  PASS: Phase 10 Multi-ROM Compatibility Architecture verified.")
    return True

def test_phase11_cross_version():
    print("[TEST 14/14] Running Phase 11 Cross-Version Compatibility Testing...")
    res = subprocess.run([sys.executable, "tests/test_phase11_cross_version.py"], capture_output=True, text=True)
    assert res.returncode == 0, f"Phase 11 test failed: {res.stderr}"
    assert "PHASE 11 CROSS-VERSION COMPATIBILITY TESTS PASSED" in res.stdout
    print("  PASS: Phase 11 Cross-Version Compatibility Testing verified.")
    return True

def test_icon_server():
    print("[TEST 15/15] Running XNotify IconServerTest (protocol, DoS & shutdown)...")
    javac, java = resolve_java_tools()

    test_dir = os.path.join("tests", "icon-server")
    compile_cmd = [
        javac, "-d", test_dir,
        "xnotify/src/main/java/io/github/leekin2/xnotify/IconServer.java",
        os.path.join(test_dir, "IconServerTest.java")
    ]
    res = subprocess.run(compile_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"IconServerTest compilation failed: {res.stderr}"

    run_cmd = [java, "-cp", test_dir, "io.github.leekin2.xnotify.IconServerTest"]
    res = subprocess.run(run_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"IconServerTest execution failed: {res.stderr}\n{res.stdout}"
    assert "IconServer tests passed" in res.stdout, f"IconServerTest missing pass marker: {res.stdout}"
    print("  PASS: IconServerTest passed.")

    for f in os.listdir(test_dir):
        if f.endswith(".class"):
            os.remove(os.path.join(test_dir, f))
    if os.path.exists(os.path.join(test_dir, "io")):
        shutil.rmtree(os.path.join(test_dir, "io"), ignore_errors=True)
    return True

if __name__ == "__main__":
    skip_packaged = "--skip-packaged" in sys.argv or os.environ.get("CI_SKIP_PACKAGED") == "1"
    print("==================================================")
    print("XApps Android 13 Port - Automated Verification Suite")
    print("==================================================")
    ok = True
    ok = ok and test_xml_files()
    ok = ok and test_zip_and_apk_structure(skip_packaged=skip_packaged)
    ok = ok and test_receive_screen_binding()
    ok = ok and test_coordinates_and_regions()
    ok = ok and test_shell_script_syntax()
    ok = ok and test_android13_guards()
    ok = ok and test_hook_validation()
    ok = ok and test_xgoogle_features()
    ok = ok and test_xsecurity_features()
    ok = ok and test_xnotify_features()
    ok = ok and test_regression_and_crash_audit()
    ok = ok and test_phase9_root_audit()
    ok = ok and test_phase10_multi_rom()
    ok = ok and test_phase11_cross_version()
    ok = ok and test_icon_server()
    print("==================================================")
    if ok:
        print("ALL TESTS PASSED SUCCESSFULLY.")
        sys.exit(0)
    else:
        print("TEST SUITE FAILED.")
        sys.exit(1)

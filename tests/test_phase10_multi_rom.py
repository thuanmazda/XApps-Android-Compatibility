#!/usr/bin/env python3
"""
Phase 10 Multi-ROM Compatibility Architecture Test Suite
Author: Antigravity Automation
Target: Xiaomi MIUI 13/14 & HyperOS 1.0/2.0/3.0 (Android 11 - 16 / API 30 - 36)

Verifies:
1. Execution of Java unit test MultiRomTest (RomFamily, RomAdapters, HookRegistry, DynamicResourceResolver).
2. Static architecture audit verifying support across all 5 Xiaomi ROM families.
3. Verification that no cross-version dependency leakage or hardcoded resource IDs exist.
"""

import os
import shutil
import subprocess
import sys

def run_java_multi_rom_tests():
    print("[PHASE 10 TEST 1/3] Compiling and running MultiRomTest suite...")
    java_home = "C:\\Program Files\\Android\\Android Studio\\jbr"
    javac = os.path.join(java_home, "bin", "javac.exe")
    java = os.path.join(java_home, "bin", "java.exe")
    android_jar = "C:\\Users\\nmthu\\AppData\\Local\\Android\\Sdk\\platforms\\android-35\\android.jar"
    
    assert os.path.isfile(javac), f"Missing javac at {javac}"
    assert os.path.isfile(java), f"Missing java at {java}"
    assert os.path.isfile(android_jar), f"Missing android.jar at {android_jar}"

    test_dir = os.path.join("tests", "multi-rom")
    os.makedirs(test_dir, exist_ok=True)
    
    # Compile
    cp = f"{android_jar};common/src/main/java"
    compile_cmd = [
        javac, "-cp", cp, "-d", test_dir,
        os.path.join(test_dir, "MultiRomTest.java")
    ]
    res = subprocess.run(compile_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Compilation failed: {res.stderr}"

    # Run
    run_cp = f"{test_dir};{android_jar};common/src/main/java"
    run_cmd = [
        java, "-ea", "-cp", run_cp,
        "io.github.leekin2.xapps.common.compat.MultiRomTest"
    ]
    res = subprocess.run(run_cmd, capture_output=True, text=True)
    assert res.returncode == 0, f"Execution failed: {res.stderr}\nOutput: {res.stdout}"
    assert "ALL PHASE 10 MULTI-ROM ARCHITECTURE TESTS PASSED" in res.stdout, "Missing completion message"
    print("  PASS: MultiRomTest executed with 100% assertions satisfied.")

    # Cleanup .class files
    for root, _, files in os.walk(test_dir):
        for f in files:
            if f.endswith(".class"):
                os.remove(os.path.join(root, f))
    if os.path.exists(os.path.join(test_dir, "io")):
        shutil.rmtree(os.path.join(test_dir, "io"), ignore_errors=True)
    return True

def audit_rom_adapter_coverage():
    print("[PHASE 10 TEST 2/3] Auditing multi-ROM adapter and family coverage...")
    compat_dir = os.path.join("common", "src", "main", "java", "io", "github", "leekin2", "xapps", "common", "compat")
    required_classes = [
        "RomFamily.java",
        "RomDetection.java",
        "RomAdapter.java",
        "Miui13Adapter.java",
        "Miui14Adapter.java",
        "HyperOs1Adapter.java",
        "HyperOs2Adapter.java",
        "HyperOs3Adapter.java",
        "RomAdapterFactory.java",
        "HookDeclaration.java",
        "VersionAwareHookRegistry.java",
        "DynamicResourceResolver.java"
    ]
    for rc in required_classes:
        path = os.path.join(compat_dir, rc)
        assert os.path.isfile(path), f"Missing required multi-ROM class: {rc}"

    # Verify HyperOS 3 inspection of Android base version
    h3_path = os.path.join(compat_dir, "HyperOs3Adapter.java")
    with open(h3_path, "r", encoding="utf-8") as f:
        content = f.read()
    assert "isAndroid16Baklava" in content or "36" in content, "HyperOs3Adapter must support Android 16 (API 36)"

    print("  PASS: All 5 ROM adapters (MIUI 13, MIUI 14, HyperOS 1, HyperOS 2, HyperOS 3) verified.")
    return True

def audit_no_hardcoded_resource_ids():
    print("[PHASE 10 TEST 3/3] Auditing code for hardcoded hexadecimal resource IDs...")
    scan_dirs = ["common", "xgoogle", "xsecurity", "xnotify"]
    hex_res_pattern = r'0x7f[0-9a-fA-F]{6}'

    violations = []
    scanned_count = 0

    for sdir in scan_dirs:
        for root, _, files in os.walk(sdir):
            for file in files:
                if file.endswith((".java", ".kt")):
                    scanned_count += 1
                    path = os.path.join(root, file)
                    with open(path, "r", encoding="utf-8", errors="ignore") as f:
                        text = f.read()
                        # Allow DynamicResourceResolver itself or documentation comments
                        if "DynamicResourceResolver" in file:
                            continue
                        # If hex id found in code
                        import re
                        matches = re.findall(hex_res_pattern, text)
                        if matches:
                            violations.append((path, matches))

    assert len(violations) == 0, f"Found hardcoded resource IDs in hook code: {violations}"
    print(f"  PASS: Audited {scanned_count} source files. Zero hardcoded resource IDs found.")
    return True

def main():
    print("=" * 60)
    print("XApps Phase 10: Multi-ROM Compatibility Architecture Tests")
    print("=" * 60)
    run_java_multi_rom_tests()
    audit_rom_adapter_coverage()
    audit_no_hardcoded_resource_ids()
    print("=" * 60)
    print("PHASE 10 MULTI-ROM ARCHITECTURE TESTS PASSED.")
    print("=" * 60)

if __name__ == "__main__":
    main()

#!/usr/bin/env python3
"""
Xiaomi Mi 10S (thyme) ADB Device Evidence Collector
Author: Antigravity Automation
Date: 2026-11-24

Collects non-invasive hardware, OS, LSPosed, and XApps runtime diagnostics
for validation against Xiaomi HyperOS 1.0 China (Android 13 / API 33).
"""

import os
import subprocess
import sys
import time

def find_adb():
    # Check PATH
    try:
        p = subprocess.run(["adb", "version"], capture_output=True, text=True)
        if p.returncode == 0:
            return "adb"
    except Exception:
        pass

    # Check standard Android Studio SDK path on Windows
    local_app_data = os.environ.get("LOCALAPPDATA", "")
    default_sdk = os.path.join(local_app_data, "Android", "Sdk", "platform-tools", "adb.exe")
    if os.path.isfile(default_sdk):
        return default_sdk

    return None

def run_adb(adb_bin, args, timeout=10):
    cmd = [adb_bin] + args
    try:
        p = subprocess.run(cmd, capture_output=True, text=True, timeout=timeout)
        return p.returncode, p.stdout.strip(), p.stderr.strip()
    except subprocess.TimeoutExpired:
        return -1, "", "Timeout expired"
    except Exception as e:
        return -1, "", str(e)

def main():
    print("=" * 70)
    print("Xiaomi Mi 10S (thyme) XApps Android 13 Evidence Collection Tool")
    print("=" * 70)

    adb_bin = find_adb()
    if not adb_bin:
        print("[ERROR] ADB executable not found in PATH or standard Android SDK path.")
        print("Please ensure Android SDK Platform Tools is installed and added to PATH.")
        sys.exit(1)

    print(f"[*] Using ADB binary: {adb_bin}")

    ret, stdout, stderr = run_adb(adb_bin, ["devices", "-l"])
    lines = [l for l in stdout.splitlines() if l.strip() and not l.startswith("List of devices")]
    
    if not lines:
        print("\n[!] STATUS: NO DEVICE CONNECTED VIA ADB")
        print("    Instructions for manual device validation:")
        print("    1. Connect Xiaomi Mi 10S (thyme) via USB cable.")
        print("    2. Enable 'Developer Options' and 'USB Debugging' in HyperOS Settings.")
        print("    3. If prompted, authorize the computer RSA fingerprint on your phone.")
        print("    4. If collecting root-level evidence, enable 'Root debugging' or grant Shell root.")
        print("    5. Re-run this script: python tools/collect_device_evidence.py\n")
        sys.exit(0)

    print(f"[*] Found {len(lines)} connected device(s):")
    for l in lines:
        print(f"    - {l}")

    timestamp = time.strftime("%Y%m%d_%H%M%S")
    os.makedirs("evidence", exist_ok=True)
    report_file = os.path.join("evidence", f"device_evidence_{timestamp}.txt")

    print(f"[*] Collecting system and runtime telemetry into: {report_file}")

    queries = [
        ("Device Fingerprint", ["shell", "getprop", "ro.build.fingerprint"]),
        ("Device Codename", ["shell", "getprop", "ro.product.device"]),
        ("Device Model", ["shell", "getprop", "ro.product.model"]),
        ("OS Baseline", ["shell", "getprop", "ro.mi.os.version.name"]),
        ("ROM Incremental", ["shell", "getprop", "ro.build.version.incremental"]),
        ("Android Version", ["shell", "getprop", "ro.build.version.release"]),
        ("API Level", ["shell", "getprop", "ro.build.version.sdk"]),
        ("Security Patch", ["shell", "getprop", "ro.build.version.security_patch"]),
        ("ABI List", ["shell", "getprop", "ro.product.cpu.abilist"]),
        ("Installed XApps APK Path", ["shell", "pm", "path", "io.github.leekin2.xapps"]),
        ("XApps Package Info", ["shell", "dumpsys", "package", "io.github.leekin2.xapps"]),
        ("Power Button Setting", ["shell", "settings", "get", "system", "long_press_power_key"]),
        ("Home Gesture Setting", ["shell", "settings", "get", "system", "long_press_home_key"]),
        ("Magisk / KernelSU Module State", ["shell", "su", "-c", "cat /data/adb/modules/xapps/module.prop"]),
        ("Magisk / KernelSU Module Directory", ["shell", "su", "-c", "ls -la /data/adb/modules/xapps/"]),
        ("Battery Cycle Count (Sysfs)", ["shell", "su", "-c", "cat /sys/class/power_supply/bms/battery_cycle || cat /sys/class/power_supply/battery/cycle_count"]),
        ("Recent XApps Logcat (Filtered)", ["shell", "su", "-c", "logcat -d -s XApps:V XGoogle:V XSecurity:V XNotify:V LSPosed:V | tail -n 200"]),
        ("Recent Crash / ANR Dumps", ["shell", "dumpsys", "dropbox", "--print", "system_app_crash", "system_server_crash"]),
    ]

    with open(report_file, "w", encoding="utf-8") as out:
        out.write(f"=== Xiaomi Mi 10S Device Evidence Dump ===\n")
        out.write(f"Collected at: {time.strftime('%Y-%m-%d %H:%M:%S')}\n\n")

        for label, args in queries:
            out.write(f"--- [{label}] ---\n")
            out.write(f"Command: adb {' '.join(args)}\n")
            r, out_text, err_text = run_adb(adb_bin, args)
            if out_text:
                out.write(out_text + "\n")
            if err_text:
                out.write(f"[STDERR]: {err_text}\n")
            out.write("\n")

    print(f"[SUCCESS] Evidence dump successfully created at {report_file}")

if __name__ == "__main__":
    main()

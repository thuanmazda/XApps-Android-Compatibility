import os
import shutil
import zipfile
import hashlib

def sha256_file(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest().upper()

def package_release():
    print("Packaging XApps Android 13 artifacts for Xiaomi Mi 10S (thyme)...")
    
    release_src_apk = os.path.join("app", "build", "outputs", "apk", "mi10sAndroid13", "release", "app-mi10sAndroid13-release.apk")
    debug_src_apk = os.path.join("app", "build", "outputs", "apk", "mi10sAndroid13", "debug", "app-mi10sAndroid13-debug.apk")
    
    assert os.path.exists(release_src_apk), f"Release source APK missing: {release_src_apk}"
    
    dest_release_apk = "XApps-1.0.6.2-thyme-a13.apk"
    dest_debug_apk = "XApps-1.0.6.2-thyme-a13-debug.apk"
    
    shutil.copy2(release_src_apk, dest_release_apk)
    if os.path.exists(debug_src_apk):
        shutil.copy2(debug_src_apk, dest_debug_apk)
    print(f"  Release APK: {dest_release_apk} ({os.path.getsize(dest_release_apk):,} bytes)")
    if os.path.exists(dest_debug_apk):
        print(f"  Debug APK:   {dest_debug_apk} ({os.path.getsize(dest_debug_apk):,} bytes)")
    
    dest_zip = "XApps-1.0.6.2-thyme-a13.zip"
    module_dir = "module"
    
    # Create Magisk / KernelSU / APatch root module ZIP containing the release APK
    with zipfile.ZipFile(dest_zip, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for root, dirs, files in os.walk(module_dir):
            dirs.sort()
            for file in sorted(files):
                full_path = os.path.join(root, file)
                arc_name = os.path.relpath(full_path, module_dir).replace("\\", "/")
                z.write(full_path, arc_name)
        # Place release APK inside ZIP as xapps.apk
        z.write(dest_release_apk, "xapps.apk")
        
    print(f"  Root Module: {dest_zip} ({os.path.getsize(dest_zip):,} bytes)")
    
    # Verify ZIP and APK integrity
    with zipfile.ZipFile(dest_zip, 'r') as z:
        assert z.testzip() is None, "ZIP file corruption detected!"
        namelist = z.namelist()
        assert "xapps.apk" in namelist, "Missing xapps.apk in root module ZIP"
        assert "customize.sh" in namelist, "Missing customize.sh in root module ZIP"
        assert "uninstall.sh" in namelist, "Missing uninstall.sh in root module ZIP"
        assert "module.prop" in namelist, "Missing module.prop in root module ZIP"
        prop_text = z.read("module.prop").decode("utf-8")
        assert "id=xapps" in prop_text, "module.prop id mismatch"
        assert "version=1.0.6.2" in prop_text, "module.prop version mismatch"
        assert "versionCode=148" in prop_text, "module.prop versionCode mismatch"
        
    with zipfile.ZipFile(dest_release_apk, 'r') as z:
        assert z.testzip() is None, "Release APK file corruption detected!"
        namelist = z.namelist()
        assert "AndroidManifest.xml" in namelist, "Missing AndroidManifest.xml in release APK"
        assert "classes.dex" in namelist, "Missing classes.dex in release APK"
        assert "lib/arm64-v8a/libdexkit.so" in namelist, "Missing libdexkit.so in release APK"
        assert "assets/xapps-module.zip" in namelist, "Missing assets/xapps-module.zip in release APK"
        
    if os.path.exists(dest_debug_apk):
        with zipfile.ZipFile(dest_debug_apk, 'r') as z:
            assert z.testzip() is None, "Debug APK file corruption detected!"
            namelist = z.namelist()
            assert "AndroidManifest.xml" in namelist, "Missing AndroidManifest.xml in debug APK"
            assert "classes.dex" in namelist, "Missing classes.dex in debug APK"
            assert "lib/arm64-v8a/libdexkit.so" in namelist, "Missing libdexkit.so in debug APK"
            assert "assets/xapps-module.zip" in namelist, "Missing assets/xapps-module.zip in debug APK"
        
    print("  Integrity verification passed for all archives.")
    
    release_apk_sha = sha256_file(dest_release_apk)
    zip_sha = sha256_file(dest_zip)
    
    lines = [f"{release_apk_sha}  {dest_release_apk}\n"]
    if os.path.exists(dest_debug_apk):
        debug_apk_sha = sha256_file(dest_debug_apk)
        lines.append(f"{debug_apk_sha}  {dest_debug_apk}\n")
    lines.append(f"{zip_sha}  {dest_zip}\n")
    checksums_content = "".join(lines)
    with open("SHA256SUMS.txt", "w", encoding="utf-8", newline="\n") as f:
        f.write(checksums_content)
        
    print("Updated SHA256SUMS.txt:")
    print(checksums_content)

if __name__ == "__main__":
    package_release()

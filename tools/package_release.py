import os
import shutil
import zipfile
import hashlib

def package_release():
    print("Packaging XApps Android 13 release artifacts for Xiaomi Mi 10S (thyme)...")
    
    src_apk = os.path.join("app", "build", "outputs", "apk", "mi10sAndroid13", "release", "app-mi10sAndroid13-release.apk")
    assert os.path.exists(src_apk), f"Source APK missing: {src_apk}"
    
    dest_apk = "XApps-1.0.6-thyme-a13.apk"
    shutil.copy2(src_apk, dest_apk)
    print(f"  Copied {src_apk} -> {dest_apk} ({os.path.getsize(dest_apk):,} bytes)")
    
    dest_zip = "XApps-1.0.6-thyme-a13.zip"
    module_dir = "module"
    
    # Create Magisk / KernelSU / APatch root module ZIP
    with zipfile.ZipFile(dest_zip, 'w', compression=zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        # Add all files from module/
        for root, dirs, files in os.walk(module_dir):
            for file in files:
                full_path = os.path.join(root, file)
                arc_name = os.path.relpath(full_path, module_dir).replace("\\", "/")
                z.write(full_path, arc_name)
        # Add xapps.apk at the root of the ZIP
        z.write(dest_apk, "xapps.apk")
        
    print(f"  Packaged {dest_zip} ({os.path.getsize(dest_zip):,} bytes)")
    
    # Verify ZIP and APK integrity
    with zipfile.ZipFile(dest_zip, 'r') as z:
        assert z.testzip() is None, "ZIP file corruption detected!"
        namelist = z.namelist()
        assert "xapps.apk" in namelist, "Missing xapps.apk in root module ZIP"
        assert "customize.sh" in namelist, "Missing customize.sh in root module ZIP"
        assert "module.prop" in namelist, "Missing module.prop in root module ZIP"
        
    with zipfile.ZipFile(dest_apk, 'r') as z:
        assert z.testzip() is None, "APK file corruption detected!"
        namelist = z.namelist()
        assert "AndroidManifest.xml" in namelist, "Missing AndroidManifest.xml in APK"
        assert "classes.dex" in namelist, "Missing classes.dex in APK"
        assert "lib/arm64-v8a/libdexkit.so" in namelist, "Missing libdexkit.so in arm64-v8a in APK"
        
    print("  Integrity verification passed.")
    
    # Compute SHA-256
    def sha256_file(path):
        h = hashlib.sha256()
        with open(path, "rb") as f:
            while chunk := f.read(65536):
                h.update(chunk)
        return h.hexdigest().upper()
        
    apk_sha = sha256_file(dest_apk)
    zip_sha = sha256_file(dest_zip)
    
    checksums_content = f"{apk_sha}  {dest_apk}\n{zip_sha}  {dest_zip}\n"
    with open("SHA256SUMS.txt", "w", encoding="utf-8") as f:
        f.write(checksums_content)
        
    print("Updated SHA256SUMS.txt:")
    print(checksums_content)
    
if __name__ == "__main__":
    package_release()

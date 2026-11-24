# XApps Android 13 Port — Release Integrity & Verification Guide

**Device Target:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**OS Target:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`) — Android 13 (API 33)  
**Release Tag:** `v1.0.6-thyme-a13`  

---

## 1. Cryptographic Hashes (SHA-256)

```text
F7DD7C0EF78B10AED0D7C479EB3880670A2922664BB10FC1B5F0C8D07964FB66  XApps-1.0.6-thyme-a13.apk
A9BD56D027CA30CFBC318FE251E868CAF49520AD9326FCB676EE3A162D1EFA09  XApps-1.0.6-thyme-a13.zip
```

---

## 2. File Verification Instructions

### 2.1 On Windows (PowerShell / Command Prompt)

```powershell
# Verify APK Hash
certutil -hashfile XApps-1.0.6-thyme-a13.apk SHA256

# Verify ZIP Hash
certutil -hashfile XApps-1.0.6-thyme-a13.zip SHA256
```

### 2.2 On Linux / macOS / Android Terminal (Termux)

```bash
# Verify with sha256sum
sha256sum -c SHA256SUMS.txt
```

Expected output:
```text
XApps-1.0.6-thyme-a13.apk: OK
XApps-1.0.6-thyme-a13.zip: OK
```

### 2.3 Archive Integrity Test

```bash
# Verify internal ZIP consistency
unzip -t XApps-1.0.6-thyme-a13.zip
```

---

## 3. Package File Manifest

### `XApps-1.0.6-thyme-a13.apk` (9,153,092 bytes)
- `AndroidManifest.xml` (API 33 baseline, LSPosed metadata, exported scopes)
- `classes.dex` (Dalvik Executable bytecode, R8 minified)
- `lib/arm64-v8a/libdexkit.so` (Native hook resolution engine)
- `res/` (Localized UI resources for English, Chinese, Turkish, Russian, Spanish)

### `XApps-1.0.6-thyme-a13.zip` (11,410,636 bytes)
- `module.prop` (Module metadata: id=xapps, name=XApps, version=1.0.6-thyme-a13, versionCode=10600)
- `customize.sh` (Installation script with API 33+ and arm64-v8a validation)
- `xapps.apk` (Embedded release APK)
- `boot-completed.sh`, `common.sh`, `post-fs-data.sh`, `service.sh`
- `system/product/priv-app/` (AndroidAutoStub, HotwordEnrollment stubs)
- `system/product/etc/permissions/` (Privapp permission grants)
- `system/product/etc/sysconfig/` (System configuration overlays)
- `calendar/GoogleCalendarSyncAdapter.apk`, `calendar/sync-setup.dex`

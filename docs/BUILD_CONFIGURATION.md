# BUILD CONFIGURATION SPECIFICATION: XAPPS ANDROID 13 PORT

**Device Target:** Xiaomi Mi 10S (`thyme` / `M2102J2SC`)  
**Operating System:** Xiaomi HyperOS 1.0 China (`V816.0.4.0.TGACNXM`) — Android 13 / API 33  
**Active Port Branch:** `android13-port`  
**Variant Identity:** `mi10sAndroid13Release`  

---

## 1. Toolchain & Runtime Environment

| Component | Selected Version | Upstream Version | Technical Rationale & Compatibility Analysis |
|---|---|---|---|
| **JDK / JRE** | OpenJDK 21.0.10 (JetBrains Runtime JBR) | Java 21 | Mandatory for Gradle 8.11+ and AGP 9.1.1. Emits Java 17 bytecode compatible with Android 13 ART runtime via D8/R8 desugaring. |
| **Android Gradle Plugin (AGP)** | 9.1.1 | 9.1.1 | Preserved upstream version. Supports modern Compose compiler plugin and desugared APIs. |
| **Gradle** | 8.11.1 (Wrapper 9.3.1 daemon) | 8.11+ / 9.3.1 | Preserved upstream Gradle build caching and Kotlin Multiplatform / Compose tasks. |
| **Build Tools** | 36.0.0 | 36.0.0 | Native support for API 33-36 compilation, `aapt2`, and D8/R8 code minification. |
| **compileSdk** | API 37 (`version = release(37)`) | API 37 | Maintained at 37 to allow compiling against modern Miuix Compose libraries, Jetpack Compose 2026.09.00, and AndroidX Core 1.17.0 without symbol degradation. |
| **targetSdk** | API 36 | API 36 | Maintained at 36 to preserve modern behavioral defaults while supporting Android 13 runtime execution. |
| **minSdk** | **API 33** (Android 13 Tiramisu) | API 35 (Android 15) | **Lowered from 35 to 33**. Allows installation and execution on Xiaomi Mi 10S running HyperOS 1.0 China (`V816.0.4.0.TGACNXM`). |
| **NDK ABI Filters** | `arm64-v8a` | `arm64-v8a` | 64-bit ARM architecture corresponding to Qualcomm Snapdragon 870 5G (`SM8250-AC`). Packages `libdexkit.so`. |
| **LSPosed API** | 102.0.0 (`io.github.libxposed:api:102.0.0`) | 102.0.0 | LSPosed modern API. Operating independently of Android SDK level; fully functional on LSPosed v1.9.2+ Zygisk under Android 13. |

---

## 2. Product Flavors & Build Variants

To avoid destabilizing generic builds while introducing dedicated tuning for the Mi 10S, `app/build.gradle` defines a dedicated `device` flavor dimension:

```groovy
flavorDimensions = ['device']
productFlavors {
    standard {
        dimension 'device'
        buildConfigField 'String', 'TARGET_DEVICE', '"generic"'
        buildConfigField 'String', 'TARGET_MODEL', '"generic"'
        buildConfigField 'int', 'TARGET_SDK_BASELINE', '33'
        buildConfigField 'String', 'TARGET_ROM', '"AOSP / Generic"'
    }
    mi10sAndroid13 {
        dimension 'device'
        minSdk 33
        buildConfigField 'String', 'TARGET_DEVICE', '"thyme"'
        buildConfigField 'String', 'TARGET_MODEL', '"M2102J2SC"'
        buildConfigField 'int', 'TARGET_SDK_BASELINE', '33'
        buildConfigField 'String', 'TARGET_ROM', '"HyperOS 1.0 China (V816.0.4.0.TGACNXM)"'
    }
}
```

### Available Build Tasks:
- `assembleMi10sAndroid13Release`: Compiles the dedicated, R8-minified, Android 13 release APK targeting the Xiaomi Mi 10S.
- `assembleMi10sAndroid13Debug`: Compiles the unminified debug APK with logging symbols for testbed analysis.
- `assembleStandardRelease`: Compiles the standard generic release APK.

---

## 3. Dependency Inventory & Resolution

| Dependency Group | Artifact & Version | Scope | Android 13 Compatibility Notes |
|---|---|---|---|
| **LSPosed API** | `io.github.libxposed:api:102.0.0` | `compileOnly` | Provides `XposedInterface`, `XposedService`. Pure interface jar, zero runtime bloat. |
| **LSPosed Service** | `io.github.libxposed:service:102.0.0` | `api` (common) | Service binder helper for IPC with LSPosed manager. |
| **Compose BOM** | `androidx.compose:compose-bom:2026.09.00` | `implementation` | Modern Compose layout and UI engine. Fully backward-compatible with API 21+. |
| **Miuix UI** | `top.yukonga.miuix.kmp:miuix-ui:0.9.4` | `implementation` | HyperOS-style UI components. Native look-and-feel matching HyperOS 1.0. |
| **Miuix Preference** | `top.yukonga.miuix.kmp:miuix-preference:0.9.4` | `implementation` | HyperOS preference screens and switch widgets. |
| **DexKit** | `org.luckypray:dexkit:2.3.0` | `implementation` | High-speed DEX bytecode search engine. Bundles `libdexkit.so` for `arm64-v8a`. |
| **AndroidX Core KTX** | `androidx.core:core-ktx:1.17.0` | `implementation` | Kotlin extensions for Android framework components. |

---

## 4. Verification & Reproducibility Commands

To reproducibly clean, compile, and assemble the dedicated Android 13 port from source:

```bash
# 1. Ensure JDK 21 environment
export JAVA_HOME="<path-to-jdk-21>"
export PATH="$JAVA_HOME/bin:$PATH"

# 2. Compile common compatibility architecture library
./gradlew :common:assembleRelease

# 3. Compile all subproject release sources
./gradlew compileReleaseSources

# 4. Assemble dedicated mi10sAndroid13 release variant
./gradlew :app:assembleMi10sAndroid13Release

# 5. Run automated validation suite
python tests/run_automated_tests.py
```

# Project Credits & Attribution

**Project:** XApps Android Compatibility Edition (Multi-ROM Port)  
**Original Repository:** [Leekin2/XApps](https://github.com/Leekin2/XApps)  
**License:** [GNU Affero General Public License v3.0 (AGPL-3.0)](file:///c:/Users/nmthu/Downloads/XAppsFork/LICENSE)

---

## 1. Primary Authorship & Development

| Role | Contributor | Scope of Contribution |
| :--- | :--- | :--- |
| **Original Creator & Lead Developer** | **[@Leekin2](https://github.com/Leekin2)** | Created XApps; designed XGoogle, XSecurity, and XNotify architecture; authored original LSPosed hooks, root module packaging, and HyperOS features. |
| **Compatibility Editor & Port Maintainer** | **[@thuanmazda](https://github.com/thuanmazda)** | Ported XApps to Android 13 (API 33) for Xiaomi Mi 10S (`thyme`); authored the Multi-ROM Architecture (MIUI 13 to HyperOS 3.0 / Android 11 to 16), ROM detection engine, version-aware hook registry, dynamic resource resolver, root module minimization, 14-suite automated verification harness, and HyperOS 1.0 Wallet/Network/Maps hotfixes (`1.0.6.1`–`1.0.6.2`). |

---

## 2. Upstream Projects & Major Dependencies

We gratefully acknowledge the foundational open-source projects, libraries, and developers whose work made XApps possible:

### Core Frameworks & Hooking Infrastructure:
- **[Coogle](https://github.com/zopulus/coogle)** by `@zopulus` (GPL-3.0): Original Google Assistant, Lens, and navigation bar hook concepts.
- **[DexKit](https://github.com/LuckyPray/DexKit)** by `@LuckyPray` (Apache-2.0): High-performance DEX pattern searching and runtime reflection analysis.
- **[LSPosed Framework](https://github.com/LSPosed/LSPosed)** & **[JingMatrix/LSPosed](https://github.com/JingMatrix/LSPosed)** (Apache-2.0 / GPL-3.0): Contemporary ART hooking engine and Zygisk module interfaces.
- **[KernelSU](https://github.com/tiann/KernelSU)** by `@tiann` (GPL-3.0): Kernel-based root management, module conventions, and Material design principles.

### Subsystem Inspiration & Hook Re-implementations:
- **[HyperCeiler](https://github.com/ReChronoRain/HyperCeiler)** by `@ReChronoRain` (AGPL-3.0): Independent re-implementation inspirations for `LockMaxFps`, `DisableGameBoosterAds`, `AllDarkMode`, and `ScramblePIN`.
- **[HyperTrust](https://github.com/StevenWin818/HyperTrust)** by `@StevenWin818` (GPL-3.0): Extend Unlock (Smart Lock) restoration design.
- **[HyperPasskey](https://github.com/Howard20181/HyperPasskey)** by `@Howard20181` (GPL-3.0): Passkey hybrid service hooks.
- **[GPhotosUnlimited](https://github.com/Rev4N1/GPhotosUnlimited)** by `@Rev4N1` (GPL-3.0): Google Photos unlimited storage profile spoofing approach.
- **[ReLocationReportEnabler](https://github.com/SherlockChiang/ReLocationReportEnabler)** by `@SherlockChiang` (MIT): Google Maps Timeline worldwide geocoder ideas.
- **[OpenStreetMap Contributors](https://www.openstreetmap.org/copyright)** (ODbL 1.0): Boundary polygon relations for Mainland China (relation 270056), Hong Kong, Macao, and Taiwan.
- **[Motion Cues Analysis](https://gist.github.com/xrh0905/978c53f427681a6d1db634d043401cd9)** by `@xrh0905`: Floating window touch-block fix design.
- **[LuckyTool](https://github.com/luckyzyx/LuckyTool)**: Additional system tuning and resource lookup references.
- **[Miuix](https://github.com/compose-miuix-ui/miuix)** (Apache-2.0): Xiaomi HyperOS style Jetpack Compose UI component library.
- **[Material Design Icons](https://github.com/google/material-design-icons)** by Google LLC (Apache-2.0): Vector iconography for action menus and settings.

---

## 3. License Notice

XApps is free, copyleft software licensed under the **GNU Affero General Public License v3.0 (AGPL-3.0)**.  
See the full license text in [`LICENSE`](file:///c:/Users/nmthu/Downloads/XAppsFork/LICENSE) and complete dependency notices in [`NOTICE`](file:///c:/Users/nmthu/Downloads/XAppsFork/NOTICE).

*XApps is an independent community project and is not affiliated with, authorized, or endorsed by Xiaomi Inc. or Google LLC.*

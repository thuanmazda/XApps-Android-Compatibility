package io.github.leekin2.xapps.common.compat;

/**
 * Xiaomi ROM Generation and Family Classification.
 * Covers legacy MIUI 13 through modern HyperOS 3.0 across Android 11 to 16.
 */
public enum RomFamily {
    /** MIUI 13 (Android 11 - 12 / API 30 - 32) */
    MIUI_13("MIUI 13", 30, 32),

    /** MIUI 14 (Android 12 - 13 / API 31 - 33) */
    MIUI_14("MIUI 14", 31, 33),

    /** HyperOS 1.0 (Android 13 - 14 / API 33 - 34) */
    HYPER_OS_1("HyperOS 1.0", 33, 34),

    /** HyperOS 2.0 (Android 14 - 15 / API 34 - 35) */
    HYPER_OS_2("HyperOS 2.0", 34, 35),

    /** HyperOS 3.0 (Android 15 - 16 / API 35 - 36) */
    HYPER_OS_3("HyperOS 3.0", 35, 36),

    /** Generic AOSP / Pixel Experience / LineageOS */
    GENERIC_AOSP("Generic AOSP", 30, 36),

    /** Unrecognized or non-Xiaomi OEM ROM */
    UNKNOWN("Unknown ROM", 1, 99);

    private final String displayName;
    private final int minSupportedApi;
    private final int maxSupportedApi;

    RomFamily(String displayName, int minSupportedApi, int maxSupportedApi) {
        this.displayName = displayName;
        this.minSupportedApi = minSupportedApi;
        this.maxSupportedApi = maxSupportedApi;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getMinSupportedApi() {
        return minSupportedApi;
    }

    public int getMaxSupportedApi() {
        return maxSupportedApi;
    }

    public boolean isSupportedApi(int api) {
        return api >= minSupportedApi && api <= maxSupportedApi;
    }

    public boolean isMiui() {
        return this == MIUI_13 || this == MIUI_14;
    }

    public boolean isHyperOs() {
        return this == HYPER_OS_1 || this == HYPER_OS_2 || this == HYPER_OS_3;
    }
}

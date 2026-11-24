package io.github.leekin2.xapps.common.compat;

import java.util.List;
import java.util.Map;

/**
 * Unit verification test for Phase 10 Multi-ROM Compatibility Architecture.
 */
public class MultiRomTest {
    public static void main(String[] args) {
        System.out.println("Running Phase 10 Multi-ROM Architecture Tests...");

        // 1. Test RomFamily API bounds
        testRomFamily();

        // 2. Test RomAdapters across MIUI 13 -> HyperOS 3
        testRomAdapters();

        // 3. Test VersionAwareHookRegistry
        testHookRegistry();

        // 4. Test DynamicResourceResolver cache
        testResourceResolver();

        // 5. Test FeatureCapabilityRegistry multi-ROM descriptors
        testFeatureRegistry();

        System.out.println("ALL PHASE 10 MULTI-ROM ARCHITECTURE TESTS PASSED.");
    }

    private static void testRomFamily() {
        assert RomFamily.MIUI_13.getMinSupportedApi() == 30 : "MIUI 13 min API invalid";
        assert RomFamily.MIUI_13.getMaxSupportedApi() == 32 : "MIUI 13 max API invalid";
        assert RomFamily.MIUI_13.isMiui() : "MIUI 13 isMiui check failed";
        assert !RomFamily.MIUI_13.isHyperOs() : "MIUI 13 isHyperOs check failed";

        assert RomFamily.MIUI_14.getMinSupportedApi() == 31 : "MIUI 14 min API invalid";
        assert RomFamily.MIUI_14.getMaxSupportedApi() == 33 : "MIUI 14 max API invalid";

        assert RomFamily.HYPER_OS_1.getMinSupportedApi() == 33 : "HyperOS 1 min API invalid";
        assert RomFamily.HYPER_OS_1.getMaxSupportedApi() == 34 : "HyperOS 1 max API invalid";
        assert RomFamily.HYPER_OS_1.isHyperOs() : "HyperOS 1 isHyperOs check failed";

        assert RomFamily.HYPER_OS_2.getMinSupportedApi() == 34 : "HyperOS 2 min API invalid";
        assert RomFamily.HYPER_OS_2.getMaxSupportedApi() == 35 : "HyperOS 2 max API invalid";

        assert RomFamily.HYPER_OS_3.getMinSupportedApi() == 35 : "HyperOS 3 min API invalid";
        assert RomFamily.HYPER_OS_3.getMaxSupportedApi() == 36 : "HyperOS 3 max API invalid";
        assert RomFamily.HYPER_OS_3.isSupportedApi(36) : "HyperOS 3 must support Android 16 (API 36)";

        System.out.println("  PASS: RomFamily enum specifications verified.");
    }

    private static void testRomAdapters() {
        // Test MIUI 13 adapter
        RomAdapter miui13 = RomAdapterFactory.getAdapter(RomFamily.MIUI_13);
        assert miui13 instanceof Miui13Adapter : "Expected Miui13Adapter";
        assert miui13.getPowerKeyRuleCandidates().length >= 2 : "MIUI 13 power key candidates missing";
        assert !miui13.supportsDisplayControl() : "MIUI 13 must not support DisplayControl";
        assert miui13.isSupportedApi(30) : "MIUI 13 should support API 30";

        // Test MIUI 14 adapter
        RomAdapter miui14 = RomAdapterFactory.getAdapter(RomFamily.MIUI_14);
        assert miui14 instanceof Miui14Adapter : "Expected Miui14Adapter";
        assert miui14.isSupportedApi(33) : "MIUI 14 should support API 33";

        // Test HyperOS 1 adapter
        RomAdapter hyper1 = RomAdapterFactory.getAdapter(RomFamily.HYPER_OS_1);
        assert hyper1 instanceof HyperOs1Adapter : "Expected HyperOs1Adapter";
        assert hyper1.isSupportedApi(33) : "HyperOS 1 should support API 33";
        assert hyper1.isSupportedApi(34) : "HyperOS 1 should support API 34";

        // Test HyperOS 2 adapter
        RomAdapter hyper2 = RomAdapterFactory.getAdapter(RomFamily.HYPER_OS_2);
        assert hyper2 instanceof HyperOs2Adapter : "Expected HyperOs2Adapter";
        assert hyper2.supportsDisplayControl() : "HyperOS 2 must support DisplayControl";
        assert hyper2.isSupportedApi(35) : "HyperOS 2 should support API 35";

        // Test HyperOS 3 adapter
        RomAdapter hyper3 = RomAdapterFactory.getAdapter(RomFamily.HYPER_OS_3);
        assert hyper3 instanceof HyperOs3Adapter : "Expected HyperOs3Adapter";
        assert hyper3.supportsDisplayControl() : "HyperOS 3 must support DisplayControl";
        assert hyper3.isSupportedApi(36) : "HyperOS 3 must support API 36 (Android 16)";

        System.out.println("  PASS: RomAdapters for MIUI 13 -> HyperOS 3 verified.");
    }

    private static void testHookRegistry() {
        // Test power key hook on MIUI 13 (API 30)
        assert VersionAwareHookRegistry.isHookApplicable("hook.power_key_assistant", RomFamily.MIUI_13, 30)
                : "Power key hook should apply to MIUI 13";

        // Test power key hook on HyperOS 1 (API 33)
        assert VersionAwareHookRegistry.isHookApplicable("hook.power_key_assistant", RomFamily.HYPER_OS_1, 33)
                : "Power key hook should apply to HyperOS 1";

        // Test Passkey CredentialManager hook (API 34+ on HyperOS only)
        assert !VersionAwareHookRegistry.isHookApplicable("hook.passkey_credential_manager", RomFamily.HYPER_OS_1, 33)
                : "Passkey hook must NOT apply on API 33";
        assert VersionAwareHookRegistry.isHookApplicable("hook.passkey_credential_manager", RomFamily.HYPER_OS_1, 34)
                : "Passkey hook must apply on HyperOS 1 (API 34)";
        assert VersionAwareHookRegistry.isHookApplicable("hook.passkey_credential_manager", RomFamily.HYPER_OS_3, 36)
                : "Passkey hook must apply on HyperOS 3 (API 36)";

        // Test Screen Recording hook (API 35+ only)
        assert !VersionAwareHookRegistry.isHookApplicable("hook.screen_recording_callback", RomFamily.HYPER_OS_1, 33)
                : "Screen recording hook must not apply on API 33";
        assert VersionAwareHookRegistry.isHookApplicable("hook.screen_recording_callback", RomFamily.HYPER_OS_2, 35)
                : "Screen recording hook must apply on HyperOS 2 (API 35)";
        assert VersionAwareHookRegistry.isHookApplicable("hook.screen_recording_callback", RomFamily.HYPER_OS_3, 36)
                : "Screen recording hook must apply on HyperOS 3 (API 36)";

        // Query by target package
        List<HookDeclaration> sysuiHooks = VersionAwareHookRegistry.getApplicableHooksForPackage("com.android.systemui", RomFamily.HYPER_OS_1, 33);
        assert sysuiHooks.size() >= 3 : "Expected at least 3 SystemUI hooks on HyperOS 1 API 33";

        System.out.println("  PASS: VersionAwareHookRegistry filtering verified.");
    }

    private static void testResourceResolver() {
        DynamicResourceResolver.clearCache();
        // Since we are running in standalone JRE test, Context is null, test safe fallbacks
        int id = DynamicResourceResolver.getIdentifier(null, "carrier_icon", "id", "com.android.systemui");
        assert id == 0 : "Null context should return 0 safely";

        int matchId = DynamicResourceResolver.resolveFirstMatchingId(null, "id", "com.android.systemui", "carrier_icon", "status_bar_carrier");
        assert matchId == 0 : "Null context match should return 0 safely";

        String str = DynamicResourceResolver.resolveString(null, "power_guide", "com.android.settings", "Default Fallback");
        assert "Default Fallback".equals(str) : "Fallback string resolution failed";

        System.out.println("  PASS: DynamicResourceResolver fallback and cache safety verified.");
    }

    private static void testFeatureRegistry() {
        // Test feature lookup
        FeatureCapabilityRegistry.FeatureDescriptor passkey = FeatureCapabilityRegistry.get("xgoogle.passkey");
        assert passkey != null : "Passkey descriptor missing";
        assert passkey.minApi == 34 : "Passkey minApi must be 34";
        assert passkey.getWarningMessage() != null : "Passkey warning message expected";

        // Test multi-ROM API support query
        assert !passkey.isSupportedOnRomAndApi(RomFamily.HYPER_OS_1, 33) : "Passkey should not be supported on API 33";
        assert passkey.isSupportedOnRomAndApi(RomFamily.HYPER_OS_1, 34) : "Passkey should be supported on API 34";
        assert passkey.isSupportedOnRomAndApi(RomFamily.HYPER_OS_3, 36) : "Passkey should be supported on HyperOS 3 (API 36)";

        FeatureCapabilityRegistry.FeatureDescriptor power = FeatureCapabilityRegistry.get("xgoogle.power_assistant");
        assert power.isSupportedOnRomAndApi(RomFamily.MIUI_13, 30) : "Power assistant should support MIUI 13";
        assert power.isSupportedOnRomAndApi(RomFamily.HYPER_OS_3, 36) : "Power assistant should support HyperOS 3";

        System.out.println("  PASS: FeatureCapabilityRegistry multi-ROM descriptors verified.");
    }
}

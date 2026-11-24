package io.github.leekin2.xapps.common.compat;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * Metadata and specification for a version-aware LSPosed framework hook.
 */
public final class HookDeclaration {
    public enum FallbackBehavior {
        LOG_AND_IGNORE,
        CALL_LEGACY_HOOK,
        SAFE_NOOP,
        DISABLE_FEATURE
    }

    public enum VerificationStatus {
        VERIFIED,
        EXPERIMENTAL,
        DEPRECATED,
        INCOMPATIBLE
    }

    public final String hookId;
    public final String description;
    public final String targetPackage;
    public final int minApi;
    public final int maxApi;
    public final Set<RomFamily> supportedRoms;
    public final String targetClass;
    public final String targetMethod;
    public final String methodSignature;
    public final FallbackBehavior fallbackBehavior;
    public final VerificationStatus verificationStatus;

    public HookDeclaration(String hookId, String description, String targetPackage,
                           int minApi, int maxApi, Set<RomFamily> supportedRoms,
                           String targetClass, String targetMethod, String methodSignature,
                           FallbackBehavior fallbackBehavior, VerificationStatus verificationStatus) {
        this.hookId = hookId;
        this.description = description;
        this.targetPackage = targetPackage;
        this.minApi = minApi;
        this.maxApi = maxApi;
        this.supportedRoms = Collections.unmodifiableSet(EnumSet.copyOf(supportedRoms));
        this.targetClass = targetClass;
        this.targetMethod = targetMethod;
        this.methodSignature = methodSignature;
        this.fallbackBehavior = fallbackBehavior;
        this.verificationStatus = verificationStatus;
    }

    public boolean isApplicable(RomFamily rom, int api) {
        return api >= minApi && api <= maxApi && supportedRoms.contains(rom);
    }
}

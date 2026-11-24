package io.github.leekin2.xapps.common.compat;

/**
 * Common abstraction interface for Xiaomi ROM family compatibility adapters.
 * Prevents hardcoding of class names, reflection targets, or resource IDs.
 */
public interface RomAdapter {
    /** The ROM family associated with this adapter. */
    RomFamily getRomFamily();

    /** Candidate class names for power button long-press interception in system_server. */
    String[] getPowerKeyRuleCandidates();

    /** Candidate class names for navigation gesture / CTS interception in SystemUI. */
    String[] getNavGestureCandidates();

    /** Candidate class names for Joyose GPU / Game Turbo interception. */
    String[] getJoyoseServiceCandidates();

    /** Candidate class names for Camera viewfinder scanning interception. */
    String[] getCameraScanCandidates();

    /** Candidate class names for SystemUI status bar view / icon controller. */
    String[] getStatusBarViewCandidates();

    /** Primary sysfs node path for real hardware battery cycle count. */
    String getBatteryCycleSysfsPath();

    /** Returns true if this ROM family supports DisplayControl reflection. */
    boolean supportsDisplayControl();

    /** Returns true if the given API level is supported by this ROM family. */
    boolean isSupportedApi(int api);
}

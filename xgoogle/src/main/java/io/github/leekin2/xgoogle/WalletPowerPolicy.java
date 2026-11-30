package io.github.leekin2.xgoogle;

/** Boundaries for native wallet routing, HyperOS power policy, and locked card preview. */
public final class WalletPowerPolicy {
    public static final String WALLET_PACKAGE = "com.google.android.apps.walletnfcrel";
    public static final String QUICKDRAW_ACTION = "com.google.android.apps.wallet.main.QUICKDRAW";
    public static final String QUICKDRAW_ACTIVITY = "com.google.android.apps.wallet.pmode.PresentationModeActivity";
    public static final String HYPEROS_DOUBLE_CLICK_SETTING = "double_click_power_key";
    public static final String HYPEROS_ACTION = "launch_QAW_wallet";

    public static final long DOUBLE_PRESS_TIMEOUT_MS = 300L;
    public static final long DUPLICATE_LAUNCH_GUARD_MS = 650L;
    public static final int ACTION_DOWN_CODE = 0;
    public static final int KEYCODE_POWER_CODE = 26;

    private WalletPowerPolicy() { }

    public static boolean isQuickDrawPreview(String activityName, String action) {
        return QUICKDRAW_ACTIVITY.equals(activityName)
                && QUICKDRAW_ACTION.equals(action);
    }

    public static boolean isGooglePayment(String paymentComponent) {
        return paymentComponent != null
                && paymentComponent.startsWith("com.google.android.gms/");
    }

    /** True when HyperOS's double-press power setting targets Google Wallet via XGoogle's action. */
    public static boolean isWalletDoublePressAction(String function) {
        return HYPEROS_ACTION.equals(function);
    }

    /**
     * Enables HyperOS 1.0's native power-key double-press delay when the Wallet switch is on and
     * double_click_power_key is set to launch_QAW_wallet, while preserving stock true results.
     */
    public static boolean shouldEnableHyperOsDoublePressDelay(
            boolean featureEnabled,
            boolean stockResult,
            String doubleClickFunction) {
        return stockResult || (featureEnabled && isWalletDoublePressAction(doubleClickFunction));
    }

    /** Intercepts ShortCutActionsUtils#triggerFunction only when Wallet is enabled for launch_QAW_wallet. */
    public static boolean shouldInterceptTriggerFunction(boolean featureEnabled, String function) {
        return featureEnabled && isWalletDoublePressAction(function);
    }

    /** Matches HyperOS BaseMiuiPhoneWindowManager's 300 ms double-press power down interval. */
    public static boolean isWithinDoublePressInterval(long previousDownMs, long currentDownMs) {
        if (previousDownMs < 0L) return false;
        long delta = currentDownMs - previousDownMs;
        return delta > 0L && delta < DOUBLE_PRESS_TIMEOUT_MS;
    }

    /**
     * Handles the HyperOS 1.0 screen-off double-press edge case only when the display is still
     * non-interactive at the second power-down event so screen-on flows never double-post.
     */
    public static boolean shouldHandleScreenOffDoublePress(
            boolean featureEnabled,
            boolean isScreenOn,
            int keyAction,
            int keyCode,
            int pressCount,
            String doubleClickFunction) {
        return featureEnabled
                && !isScreenOn
                && keyAction == ACTION_DOWN_CODE
                && keyCode == KEYCODE_POWER_CODE
                && pressCount == 2
                && isWalletDoublePressAction(doubleClickFunction);
    }

    /**
     * Permits QuickDraw presentation over the lock screen and screen-on wake only for Google
     * Wallet's PresentationModeActivity + QUICKDRAW intent while the feature switch is enabled.
     */
    public static boolean shouldAllowLockScreenQuickDraw(
            boolean featureEnabled,
            String componentName,
            String action) {
        if (!featureEnabled || !QUICKDRAW_ACTION.equals(action) || componentName == null) {
            return false;
        }
        return QUICKDRAW_ACTIVITY.equals(componentName)
                || (WALLET_PACKAGE + "/" + QUICKDRAW_ACTIVITY).equals(componentName);
    }

    /** Restores the previous double_click_power_key backup on disable only if XGoogle's value is still active. */
    public static boolean shouldRestoreBackupOnDisable(String currentValue) {
        return HYPEROS_ACTION.equals(currentValue);
    }

    /** Thread-safe launch debounce guard preventing duplicate QuickDraw launches without background threads. */
    public static final class LaunchDebounce {
        private boolean hasLaunched;
        private long lastLaunchElapsedMs;

        public boolean tryAcquire(long nowElapsedMs) {
            return tryAcquire(nowElapsedMs, DUPLICATE_LAUNCH_GUARD_MS);
        }

        public synchronized boolean tryAcquire(long nowElapsedMs, long guardMs) {
            if (guardMs <= 0L) {
                hasLaunched = true;
                lastLaunchElapsedMs = nowElapsedMs;
                return true;
            }
            if (hasLaunched) {
                long elapsed = nowElapsedMs - lastLaunchElapsedMs;
                if (elapsed < 0L || elapsed < guardMs) {
                    return false;
                }
            }
            hasLaunched = true;
            lastLaunchElapsedMs = nowElapsedMs;
            return true;
        }

        public synchronized void reset() {
            hasLaunched = false;
            lastLaunchElapsedMs = 0L;
        }
    }
}

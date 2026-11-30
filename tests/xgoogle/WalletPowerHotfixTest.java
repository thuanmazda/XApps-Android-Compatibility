package io.github.leekin2.xgoogle.test;

import io.github.leekin2.xgoogle.WalletPowerPolicy;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Phase 16 regression suite for the XGoogle Wallet Double-Press Power Hotfix.
 * Exercises real WalletPowerPolicy decision & concurrency helpers alongside static contract
 * verification of WalletPowerHooks, WalletPreviewHooks, CompanionInstaller, SettingsConnection,
 * MainActivity, PowerKeyWalletOption, and HyperOS 1.0 / API 33 root module shell scripts.
 */
public final class WalletPowerHotfixTest {

    public static void main(String[] args) throws Exception {
        System.out.println("Starting Phase 16 Wallet Power Hotfix Regression Tests...");

        testCase1SinglePress();
        testCase2DoublePressWithinInterval();
        testCase3TwoPressesOutsideInterval();
        testCase4FeatureDisabled();
        testCase5WalletUnavailableFallback();
        testCase6DuplicateCallbackPrevention();
        testCase7LockScreenAndScreenOffLaunch();
        testCase8IsolatedHookRegistrationAndGuards();
        testCase9PersistenceApatchAndSafeDisableRestore();

        System.out.println("ALL WALLET POWER HOTFIX REGRESSION TESTS PASSED (9/9 cases).");
    }

    /** Case 1: Single press must not be misclassified as a Wallet double press or delay unrelated shortcuts. */
    private static void testCase1SinglePress() {
        System.out.println("[WALLET HOTFIX 1/9] Single press handling...");
        check(!WalletPowerPolicy.isWithinDoublePressInterval(1000L, 1000L),
                "Same-timestamp press must not qualify as double press");
        check(!WalletPowerPolicy.shouldHandleScreenOffDoublePress(
                        true, false, WalletPowerPolicy.ACTION_DOWN_CODE,
                        WalletPowerPolicy.KEYCODE_POWER_CODE, 1, WalletPowerPolicy.HYPEROS_ACTION),
                "pressCount=1 must never trigger screen-off double press");
        check(!WalletPowerPolicy.shouldEnableHyperOsDoublePressDelay(true, false, "none"),
                "Double-click=none must not enable HyperOS delay");
        check(!WalletPowerPolicy.shouldEnableHyperOsDoublePressDelay(true, false, "launch_camera"),
                "Double-click=launch_camera must not be altered by Wallet delay hook");
        check(WalletPowerPolicy.shouldEnableHyperOsDoublePressDelay(true, true, "mi_pay"),
                "Stock true result for mi_pay must remain preserved");
        System.out.println("  PASS: Single press and unrelated shortcuts stay untouched.");
    }

    /** Case 2: Double press within accepted interval (<300ms). */
    private static void testCase2DoublePressWithinInterval() {
        System.out.println("[WALLET HOTFIX 2/9] Double press within <300ms interval...");
        check(WalletPowerPolicy.DOUBLE_PRESS_TIMEOUT_MS == 300L, "Expected 300ms double press timeout");
        check(WalletPowerPolicy.ACTION_DOWN_CODE == 0, "Expected ACTION_DOWN_CODE == 0");
        check(WalletPowerPolicy.KEYCODE_POWER_CODE == 26, "Expected KEYCODE_POWER_CODE == 26");
        check("launch_QAW_wallet".equals(WalletPowerPolicy.HYPEROS_ACTION), "Expected launch_QAW_wallet action");

        check(WalletPowerPolicy.isWithinDoublePressInterval(0L, 250L), "0->250ms must match");
        check(WalletPowerPolicy.isWithinDoublePressInterval(1000L, 1001L), "1ms delta must match");
        check(WalletPowerPolicy.isWithinDoublePressInterval(1000L, 1299L), "299ms delta must match (<300ms)");

        check(WalletPowerPolicy.isWalletDoublePressAction("launch_QAW_wallet"), "launch_QAW_wallet must match");
        check(!WalletPowerPolicy.isWalletDoublePressAction("mi_pay"), "mi_pay must not match Wallet action");
        check(!WalletPowerPolicy.isWalletDoublePressAction(null), "null action must not match");

        check(WalletPowerPolicy.shouldEnableHyperOsDoublePressDelay(true, false, "launch_QAW_wallet"),
                "Enabled Wallet + launch_QAW_wallet must enable HyperOS delay");
        check(WalletPowerPolicy.shouldInterceptTriggerFunction(true, "launch_QAW_wallet"),
                "Enabled Wallet + launch_QAW_wallet must intercept triggerFunction");
        System.out.println("  PASS: Double press within <300ms routes cleanly.");
    }

    /** Case 3: Two presses outside interval (>=300ms). */
    private static void testCase3TwoPressesOutsideInterval() throws IOException {
        System.out.println("[WALLET HOTFIX 3/9] Two presses outside >=300ms interval...");
        check(!WalletPowerPolicy.isWithinDoublePressInterval(1000L, 1300L),
                "Exact 300ms boundary must be outside <300ms window");
        check(!WalletPowerPolicy.isWithinDoublePressInterval(1000L, 1500L),
                "500ms interval must be outside <300ms window");
        check(!WalletPowerPolicy.isWithinDoublePressInterval(1000L, 900L),
                "Negative delta must return false");
        check(!WalletPowerPolicy.isWithinDoublePressInterval(-1L, 100L),
                "Negative previous timestamp sentinel must return false");

        String hooks = read("xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/migration/WalletPowerHooks.kt");
        check(hooks.contains("needDelayPowerKey"), "WalletPowerHooks must hook needDelayPowerKey");
        check(hooks.contains("mPressPowerKeyCount"), "WalletPowerHooks must check mPressPowerKeyCount");
        System.out.println("  PASS: Presses >=300ms apart are rejected.");
    }

    /** Case 4: Feature disabled keeps stock HyperOS behavior intact. */
    private static void testCase4FeatureDisabled() {
        System.out.println("[WALLET HOTFIX 4/9] Feature disabled fallback...");
        check(!WalletPowerPolicy.shouldEnableHyperOsDoublePressDelay(false, false, "launch_QAW_wallet"),
                "Disabled Wallet must not force HyperOS power delay");
        check(WalletPowerPolicy.shouldEnableHyperOsDoublePressDelay(false, true, "mi_pay"),
                "Disabled Wallet must preserve stock delay when stockResult is true");
        check(!WalletPowerPolicy.shouldInterceptTriggerFunction(false, "launch_QAW_wallet"),
                "Disabled Wallet must not intercept triggerFunction");
        check(!WalletPowerPolicy.shouldHandleScreenOffDoublePress(
                        false, false, WalletPowerPolicy.ACTION_DOWN_CODE,
                        WalletPowerPolicy.KEYCODE_POWER_CODE, 2, WalletPowerPolicy.HYPEROS_ACTION),
                "Disabled Wallet must not handle screen-off double press");
        check(!WalletPowerPolicy.shouldAllowLockScreenQuickDraw(
                        false, WalletPowerPolicy.QUICKDRAW_ACTIVITY, WalletPowerPolicy.QUICKDRAW_ACTION),
                "Disabled Wallet must not allow QuickDraw lock-screen bypass");
        System.out.println("  PASS: Feature disabled leaves all stock HyperOS behavior untouched.");
    }

    /** Case 5: Wallet unavailable or disabled fallback returns false cleanly without crashing system_server. */
    private static void testCase5WalletUnavailableFallback() throws IOException {
        System.out.println("[WALLET HOTFIX 5/9] Wallet unavailable fallback...");
        String hooks = read("xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/migration/WalletPowerHooks.kt");
        check(hooks.contains("private fun openGoogleWallet(context: Context, user: Int): Boolean"),
                "openGoogleWallet must return Boolean");
        check(hooks.contains("packageInfo.applicationInfo?.enabled == false"),
                "openGoogleWallet must verify Wallet app is enabled");
        check(hooks.contains("intent.resolveActivity(context.packageManager)"),
                "openGoogleWallet must verify QuickDraw activity resolves");
        check(hooks.contains("catch (t: Throwable)") && hooks.contains("return false"),
                "openGoogleWallet must catch Throwable and return false cleanly");
        check(hooks.contains("val launched = openGoogleWallet(context, currentUser())")
                        && hooks.contains("if (!launched) launchDebounce.reset()")
                        && hooks.contains("param.result = launched"),
                "triggerFunction hook must reset debounce and return false cleanly when Wallet is unavailable");
        System.out.println("  PASS: Wallet unavailable/disabled fallback handles failures gracefully.");
    }

    /** Case 6: Duplicate callback prevention via LaunchDebounce and single-overload hooking. */
    private static void testCase6DuplicateCallbackPrevention() throws Exception {
        System.out.println("[WALLET HOTFIX 6/9] Duplicate callback prevention (LaunchDebounce)...");
        check(WalletPowerPolicy.DUPLICATE_LAUNCH_GUARD_MS == 650L, "Expected 650ms guard window");

        WalletPowerPolicy.LaunchDebounce debounce = new WalletPowerPolicy.LaunchDebounce();
        check(debounce.tryAcquire(100L, 650L), "Initial launch at small timestamp (<guardMs) must succeed");
        check(!debounce.tryAcquire(200L, 650L), "Duplicate within 100ms must be blocked");
        check(!debounce.tryAcquire(749L, 650L), "Duplicate at 649ms elapsed must be blocked");
        check(debounce.tryAcquire(750L, 650L), "Launch at exact 650ms boundary must succeed");
        check(!debounce.tryAcquire(700L, 650L), "Out-of-order backward timestamp must be blocked");
        debounce.reset();
        check(debounce.tryAcquire(700L), "Default tryAcquire(now) after reset must succeed");
        check(!debounce.tryAcquire(1349L), "Default tryAcquire(now) must enforce DUPLICATE_LAUNCH_GUARD_MS (650ms)");
        check(debounce.tryAcquire(1350L), "Default tryAcquire(now) after 650ms must succeed");

        // Multi-thread concurrency verification
        debounce.reset();
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger acquired = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        try {
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    if (debounce.tryAcquire(5000L, 650L)) {
                        acquired.incrementAndGet();
                    }
                    return null;
                }));
            }
            check(ready.await(5, TimeUnit.SECONDS), "Worker threads failed to reach latch");
            start.countDown();
            for (Future<?> f : futures) {
                f.get(5, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }
        check(acquired.get() == 1, "Exactly one thread must acquire LaunchDebounce, got " + acquired.get());

        String hooks = read("xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/migration/WalletPowerHooks.kt");
        check(hooks.contains("if (isScreenOn) return"),
                "interceptPowerKey hook must fast-path return when isScreenOn == true");
        check(hooks.contains("Boolean::class.javaPrimitiveType!!")
                        && countOccurrences(hooks, "\"triggerFunction\"") == 2,
                "Only 5-arg triggerFunction overload should be hooked (checked once + hooked once)");
        check(hooks.contains("launchDebounce.tryAcquire"),
                "WalletPowerHooks must enforce launchDebounce.tryAcquire");
        System.out.println("  PASS: Duplicate callbacks prevented across concurrency and hook dispatch.");
    }

    /** Case 7: Lock-screen & screen-off launch request while preserving real lock-screen auth. */
    private static void testCase7LockScreenAndScreenOffLaunch() throws IOException {
        System.out.println("[WALLET HOTFIX 7/9] Lock-screen & screen-off launch + auth preservation...");
        check(WalletPowerPolicy.shouldAllowLockScreenQuickDraw(
                        true, WalletPowerPolicy.QUICKDRAW_ACTIVITY, WalletPowerPolicy.QUICKDRAW_ACTION),
                "QuickDraw activity + action must be allowed when enabled");
        check(WalletPowerPolicy.shouldAllowLockScreenQuickDraw(
                        true,
                        WalletPowerPolicy.WALLET_PACKAGE + "/" + WalletPowerPolicy.QUICKDRAW_ACTIVITY,
                        WalletPowerPolicy.QUICKDRAW_ACTION),
                "Flattened Wallet QuickDraw ComponentName must be allowed when enabled");
        check(!WalletPowerPolicy.shouldAllowLockScreenQuickDraw(
                        true, "com.evil.pkg/" + WalletPowerPolicy.QUICKDRAW_ACTIVITY, WalletPowerPolicy.QUICKDRAW_ACTION),
                "Foreign package impersonating QuickDraw class name must be rejected");
        check(!WalletPowerPolicy.shouldAllowLockScreenQuickDraw(
                        true, "com.google.android.apps.wallet.MainActivity", WalletPowerPolicy.QUICKDRAW_ACTION),
                "Full Wallet activity must never be allowed over lock screen");
        check(!WalletPowerPolicy.shouldAllowLockScreenQuickDraw(
                        true, WalletPowerPolicy.QUICKDRAW_ACTIVITY, "android.intent.action.MAIN"),
                "Non-QUICKDRAW action must never be allowed over lock screen");

        check(WalletPowerPolicy.shouldHandleScreenOffDoublePress(
                        true, false, WalletPowerPolicy.ACTION_DOWN_CODE,
                        WalletPowerPolicy.KEYCODE_POWER_CODE, 2, WalletPowerPolicy.HYPEROS_ACTION),
                "Screen-off ACTION_DOWN KEYCODE_POWER pressCount=2 launch_QAW_wallet must be handled");
        check(!WalletPowerPolicy.shouldHandleScreenOffDoublePress(
                        true, true, WalletPowerPolicy.ACTION_DOWN_CODE,
                        WalletPowerPolicy.KEYCODE_POWER_CODE, 2, WalletPowerPolicy.HYPEROS_ACTION),
                "Screen-on must return false in screen-off handler to avoid double posting");
        check(!WalletPowerPolicy.shouldHandleScreenOffDoublePress(
                        true, false, 1, WalletPowerPolicy.KEYCODE_POWER_CODE, 2, WalletPowerPolicy.HYPEROS_ACTION),
                "ACTION_UP must not trigger screen-off handler");
        check(!WalletPowerPolicy.shouldHandleScreenOffDoublePress(
                        true, false, WalletPowerPolicy.ACTION_DOWN_CODE, 25, 2, WalletPowerPolicy.HYPEROS_ACTION),
                "Non-power key must not trigger screen-off handler");
        check(!WalletPowerPolicy.shouldHandleScreenOffDoublePress(
                        true, false, WalletPowerPolicy.ACTION_DOWN_CODE,
                        WalletPowerPolicy.KEYCODE_POWER_CODE, 3, WalletPowerPolicy.HYPEROS_ACTION),
                "Triple press must not re-trigger screen-off double press handler");

        String hooks = read("xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/migration/WalletPowerHooks.kt");
        check(hooks.contains("canShowWhenLocked") && hooks.contains("canTurnScreenOn"),
                "ActivityRecord must hook both canShowWhenLocked and canTurnScreenOn");
        check(hooks.contains("if (powerManager.isInteractive) return")
                        && hooks.contains("WAKE_DETAILS_DOUBLE_CLICK_POWER = \"double_click_power\"")
                        && hooks.contains("wakeUp"),
                "triggerFunction must wake display only when !isInteractive with 3-arg/2-arg wakeUp fallback");
        check(hooks.contains("onActivityDestroyed") && hooks.contains("unregisterScreenOffReceiver")
                        && hooks.contains("screenOffReceivers.containsKey(activity)"),
                "showOverLockScreen must prevent duplicate receiver registration and unregister on destroy");

        String preview = read("xgoogle/src/main/java/io/github/leekin2/xgoogle/WalletPreviewHooks.java");
        check(preview.contains("requestDismissKeyguard"),
                "WalletPreviewHooks must preserve KeyguardManager#requestDismissKeyguard lock auth");
        check(preview.contains("onScreenOff") && preview.contains("isScreenOff")
                        && preview.contains("\"onStop\"") && preview.contains("\"onDestroy\""),
                "WalletPreviewHooks must clear holding on screen-off / stop / destroy");
        System.out.println("  PASS: Lock-screen QuickDraw, screen-off wake, receiver cleanup, and real auth verified.");
    }

    /** Case 8: Hook unavailable / isolated registration failure handling and API guards. */
    private static void testCase8IsolatedHookRegistrationAndGuards() throws IOException {
        System.out.println("[WALLET HOTFIX 8/9] Hook isolation, API guards, and PowerKeyWalletOption hygiene...");
        String hooks = read("xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/migration/WalletPowerHooks.kt");
        check(countOccurrences(hooks, "runCatching {") >= 8,
                "Each hook registration in WalletPowerHooks must have its own isolated runCatching block");
        check(hooks.contains("AndroidVersionCompat.isAtLeastVanillaIceCream()"),
                "SystemUI onWalletLaunchGestureDetected hook must be gated cleanly on API 35+");

        String option = read("xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/migration/PowerKeyWalletOption.kt");
        check(option.contains("findClassIfExists(ACTIVITY, loader)"),
                "PowerKeyWalletOption must quietly skip missing DoubleClickPowerKeySettingsActivity on HyperOS 1.0");
        check(!option.contains("Lw/b") && !option.contains("Lq/g") && !option.contains("GestureShortcutSettingsSelectActivity"),
                "PowerKeyWalletOption must not hook fragile obfuscated com.miui.miinput classes");
        System.out.println("  PASS: All hooks cleanly isolated and API/ROM gated.");
    }

    /** Case 9: Reboot/config persistence, APatch detection, safe disable restore, and scope recovery. */
    private static void testCase9PersistenceApatchAndSafeDisableRestore() throws IOException {
        System.out.println("[WALLET HOTFIX 9/9] Persistence, APatch detection, safe restore, and scope retention...");
        check(WalletPowerPolicy.shouldRestoreBackupOnDisable("launch_QAW_wallet"),
                "Backup should be restored when double_click_power_key still equals launch_QAW_wallet");
        check(!WalletPowerPolicy.shouldRestoreBackupOnDisable("launch_camera"),
                "Manual user change to launch_camera must not be overwritten on disable");
        check(!WalletPowerPolicy.shouldRestoreBackupOnDisable("mi_pay"),
                "Manual user change to mi_pay must not be overwritten on disable");
        check(!WalletPowerPolicy.shouldRestoreBackupOnDisable("none"),
                "none must not trigger restore overwrite");
        check(!WalletPowerPolicy.shouldRestoreBackupOnDisable(null),
                "null must not trigger restore overwrite");

        String companion = read("xgoogle/src/main/java/io/github/leekin2/xgoogle/CompanionInstaller.java");
        check(companion.contains("su -v 2>/dev/null")
                        && companion.contains("*APatch*|*FolkPatch*")
                        && companion.contains("/data/adb/apd module install"),
                "CompanionInstaller must detect active APatch via su -v before stale ksud fallback");
        check(companion.contains("if [ \\\"$cur\\\" = \" + action + \" ]")
                        || companion.contains("if [ \"$cur\" = "),
                "CompanionInstaller.applyHyperOsWalletPower(false) must restore only if double_click_power_key == launch_QAW_wallet");

        String bootScript = read("module/boot-completed.sh");
        check(bootScript.contains("[ \"$(getprop ro.build.version.sdk)\" -ge 34 ]"),
                "boot-completed.sh must guard cmd role get-role-holders on SDK >= 34");

        String statusScript = read("module/status.sh");
        check(statusScript.contains("su -v")
                        && statusScript.contains("*APatch*|*FolkPatch*) [ -x /data/adb/ap/bin/busybox ]"),
                "status.sh must prefer active APatch BusyBox via su -v");

        String uninstallScript = read("module/uninstall.sh");
        check(uninstallScript.contains("launch_QAW_wallet") && uninstallScript.contains("xgoogle_double_click_power_key"),
                "uninstall.sh must safely restore double_click_power_key only if launch_QAW_wallet");

        String settingsConn = read("xgoogle/src/main/java/io/github/leekin2/xgoogle/SettingsConnection.java");
        check(settingsConn.contains("requestMissingWalletScope") && settingsConn.contains("WalletPowerPolicy.WALLET_PACKAGE"),
                "SettingsConnection must re-check enabled WALLET_PACKAGE scope on connect");

        String mainActivity = read("xgoogle/src/main/kotlin/io/github/leekin2/xgoogle/MainActivity.kt");
        check(mainActivity.contains("if (enabled) requestFeatureScopes(key)")
                        && mainActivity.contains("onScopeRequestApproved")
                        && mainActivity.contains("errLsposedParasitic"),
                "MainActivity must request scopes only after saveSetting succeeds, avoid permanent wallet scope_asked suppression, and handle parasitic LSPosed");
        System.out.println("  PASS: Reboot persistence, APatch detection, safe restore, and scope recovery verified.");
    }

    private static String read(String relativePath) throws IOException {
        Path path = Paths.get(relativePath);
        return Files.readString(path, StandardCharsets.UTF_8);
    }

    private static int countOccurrences(String text, String needle) {
        int count = 0;
        int idx = 0;
        while ((idx = text.indexOf(needle, idx)) >= 0) {
            count++;
            idx += needle.length();
        }
        return count;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}

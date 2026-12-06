package io.github.leekin2.xgoogle.migration

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.os.UserHandle
import android.view.KeyEvent
import io.github.leekin2.xapps.common.compat.AndroidVersionCompat
import io.github.leekin2.xgoogle.FeatureConfig
import io.github.leekin2.xgoogle.FeaturePolicy
import io.github.leekin2.xgoogle.WalletPowerPolicy
import io.github.leekin2.xgoogle.WalletPreviewHooks
import io.github.leekin2.xgoogle.migration.AssistantRuntime.installedHooks
import io.github.leekin2.xgoogle.migration.compat.ModernMethodHook
import io.github.leekin2.xgoogle.migration.compat.ModernReflect
import java.lang.reflect.Field
import java.lang.reflect.Method
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.atomic.AtomicBoolean

/** Native wallet route; member bindings are resolved once per process. */
internal object WalletPowerHooks {
    private const val WAKE_REASON_DOUBLE_CLICK_POWER = 5
    private const val WAKE_DETAILS_DOUBLE_CLICK_POWER = "double_click_power"

    private val launchDebounce = WalletPowerPolicy.LaunchDebounce()
    private val screenOffReceivers = Collections.synchronizedMap(WeakHashMap<Activity, BroadcastReceiver>())
    private val lifecycleCleanupRegistered = AtomicBoolean(false)
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val startActivityAsUserMethod: Method by lazy {
        Context::class.java.getMethod("startActivityAsUser", Intent::class.java, UserHandle::class.java)
    }
    private val currentApplicationMethod: Method by lazy {
        Class.forName("android.app.ActivityThread").getMethod("currentApplication")
    }
    fun hookPackage(packageName: String, loader: ClassLoader) {
        if (packageName != WalletPowerPolicy.WALLET_PACKAGE) return
        showOverLockScreen()
    }

    private fun unregisterScreenOffReceiver(activity: Activity) {
        val receiver = synchronized(screenOffReceivers) { screenOffReceivers.remove(activity) } ?: return
        runCatching { activity.unregisterReceiver(receiver) }
    }

    private fun ensureLifecycleCleanup(activity: Activity) {
        val app = activity.application ?: return
        if (!lifecycleCleanupRegistered.compareAndSet(false, true)) return
        app.registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityCreated(a: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(a: Activity) = Unit
            override fun onActivityResumed(a: Activity) = Unit
            override fun onActivityPaused(a: Activity) = Unit
            override fun onActivityStopped(a: Activity) = Unit
            override fun onActivitySaveInstanceState(a: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(a: Activity) {
                unregisterScreenOffReceiver(a)
            }
        })
    }

    /**
     * On HyperOS the tap-to-pay screen opened by the power key waits behind the lock screen until
     * it is unlocked. Show it over the lock screen like on Pixel; paying still needs Google's own
     * verification.
     */
    private fun showOverLockScreen() {
        val key = "wallet:show-over-lockscreen"
        if (!installedHooks.add(key)) return
        runCatching {
            ModernReflect.findAndHookMethod(android.app.Instrumentation::class.java, "callActivityOnCreate",
                Activity::class.java, Bundle::class.java,
                object : ModernMethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        val activity = param.args.firstOrNull() as? Activity ?: return
                        if (!FeatureConfig.enabled(FeaturePolicy.WALLET)) return
                        val className = activity.componentName?.className ?: return
                        if (!WalletPowerPolicy.isQuickDrawPreview(className, activity.intent?.action)) return
                        activity.setShowWhenLocked(true)
                        activity.setTurnScreenOn(true)
                        if (activity.isFinishing || activity.isDestroyed) return
                        ensureLifecycleCleanup(activity)
                        // Not still over the lock screen the next time the phone wakes; always clean up on destroy.
                        synchronized(screenOffReceivers) {
                            if (screenOffReceivers.containsKey(activity)) return
                            val receiver = object : BroadcastReceiver() {
                                override fun onReceive(context: Context, intent: Intent) {
                                    unregisterScreenOffReceiver(activity)
                                    WalletPreviewHooks.onScreenOff()
                                    runCatching {
                                        if (!activity.isFinishing && !activity.isDestroyed) {
                                            activity.finish()
                                        }
                                    }
                                }
                            }
                            runCatching {
                                activity.registerReceiver(
                                    receiver,
                                    IntentFilter(Intent.ACTION_SCREEN_OFF),
                                    Context.RECEIVER_EXPORTED,
                                )
                                screenOffReceivers[activity] = receiver
                            }.onFailure {
                                HookLog.w("WalletPowerHooks", "Failed to register screen-off receiver", it)
                            }
                        }
                    }
                },
            )
            HookLog.i("WalletPowerHooks", "Tap-to-pay screen shows over the lock screen")
        }.onFailure {
            installedHooks.remove(key)
            HookLog.w("WalletPowerHooks", "Tap-to-pay screen stays behind the lock screen", it)
        }
    }

    fun hook(loader: ClassLoader) {
        hookHyperOs(loader)
    }

    /** Google Wallet's tap-to-pay screen; it shows over the lock screen and asks for the lock itself. */
    private fun openGoogleWallet(context: Context, user: Int): Boolean {
        val packageInfo = runCatching {
            context.packageManager.getPackageInfo(WalletPowerPolicy.WALLET_PACKAGE, 0)
        }.getOrNull() ?: return false
        if (packageInfo.applicationInfo?.enabled == false) {
            HookLog.w("WalletPowerHooks", "Google Wallet is disabled; HyperOS handles the power key")
            return false
        }
        val intent = Intent(WalletPowerPolicy.QUICKDRAW_ACTION)
            .setClassName(WalletPowerPolicy.WALLET_PACKAGE, WalletPowerPolicy.QUICKDRAW_ACTIVITY)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                // It shows over the lock screen: close it once it is left or the screen goes off.
                or Intent.FLAG_ACTIVITY_NO_HISTORY or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS)
        if (runCatching { intent.resolveActivity(context.packageManager) }.getOrNull() == null) {
            HookLog.w("WalletPowerHooks", "Google Wallet QuickDraw activity unavailable; HyperOS handles the power key")
            return false
        }
        return try {
            startActivityAsUserMethod.invoke(context, intent, UserHandle.getUserHandleForUid(user * 100000))
            true
        } catch (t: Throwable) {
            HookLog.w("WalletPowerHooks", "Google Wallet not opened; HyperOS handles the power key", t)
            false
        }
    }

    private fun currentUser(): Int = AssistantRuntime.resolveCurrentUserId()

    private fun wakeScreenIfNeeded(context: Context, shortcutPowerManager: PowerManager?) {
        val powerManager = shortcutPowerManager ?: context.getSystemService(PowerManager::class.java) ?: return
        if (powerManager.isInteractive) return
        val now = SystemClock.uptimeMillis()
        runCatching {
            PowerManager::class.java.getMethod(
                "wakeUp",
                Long::class.javaPrimitiveType,
                Int::class.javaPrimitiveType,
                String::class.java,
            ).invoke(powerManager, now, WAKE_REASON_DOUBLE_CLICK_POWER, WAKE_DETAILS_DOUBLE_CLICK_POWER)
        }.recoverCatching {
            PowerManager::class.java.getMethod(
                "wakeUp",
                Long::class.javaPrimitiveType,
                String::class.java,
            ).invoke(powerManager, now, WAKE_DETAILS_DOUBLE_CLICK_POWER)
        }.onFailure {
            HookLog.w("WalletPowerHooks", "PowerManager.wakeUp failed; continuing Wallet launch", it)
        }
    }

    private fun isAllowedQuickDrawRecord(
        recordObject: Any?,
        componentField: Field,
        intentField: Field,
    ): Boolean {
        val instance = recordObject ?: return false
        val name = componentField.get(instance) as? android.content.ComponentName ?: return false
        if (name.packageName != WalletPowerPolicy.WALLET_PACKAGE) return false
        val action = (intentField.get(instance) as? Intent)?.action
        return WalletPowerPolicy.shouldAllowLockScreenQuickDraw(
            FeatureConfig.enabled(FeaturePolicy.WALLET),
            name.flattenToString(),
            action,
        )
    }

    /**
     * HyperOS 4 opens the wallet role holder's quick access wallet on a double press of the power
     * key. Google's quick access wallet lives in Play services, not in Google Wallet, so HyperOS
     * finds no wallet and only shows "Can't open the default wallet". Open Google Wallet instead.
     */
    /**
     * HyperOS has its own "Show on lock screen" app permission, and a reinstalled Google Wallet
     * starts without it: the tap-to-pay screen then stays behind the lock screen. Let that one
     * screen show over the lock screen while the Wallet switch is on.
     */
    private fun showQuickDrawWhenLocked(loader: ClassLoader) {
        val key = "wallet:show-quickdraw-when-locked"
        if (!installedHooks.add(key)) return
        val record = runCatching {
            ModernReflect.findClass("com.android.server.wm.ActivityRecord", loader)
        }.onFailure {
            installedHooks.remove(key)
            HookLog.w("WalletPowerHooks", "Tap-to-pay screen left to HyperOS's lock screen permission", it)
        }.getOrNull() ?: return
        val component = runCatching { ModernReflect.findField(record, "mActivityComponent") }.getOrNull() ?: run {
            installedHooks.remove(key)
            return
        }
        val intentField = runCatching { ModernReflect.findField(record, "intent") }.getOrNull() ?: run {
            installedHooks.remove(key)
            return
        }
        runCatching {
            ModernReflect.findAndHookMethod(record, "canShowWhenLocked", object : ModernMethodHook() {
                override fun afterHookedMethod(param: MethodHookParam) {
                    if (param.result == true) return
                    // Only while the switch is on. Not gated on mShowWhenLocked: with the permission
                    // off HyperOS never records the screen's own request (XGoogle's Wallet hook makes it).
                    if (isAllowedQuickDrawRecord(param.thisObject, component, intentField)) param.result = true
                }
            })
            HookLog.i("WalletPowerHooks", "Tap-to-pay screen may show over the HyperOS lock screen")
        }.onFailure {
            installedHooks.remove(key)
            HookLog.w("WalletPowerHooks", "Tap-to-pay screen left to HyperOS's lock screen permission", it)
        }

        val turnOnKey = "wallet:turn-screen-on-quickdraw"
        if (installedHooks.add(turnOnKey)) {
            runCatching {
                ModernReflect.findAndHookMethod(record, "canTurnScreenOn", object : ModernMethodHook() {
                    override fun afterHookedMethod(param: MethodHookParam) {
                        if (param.result == true) return
                        if (isAllowedQuickDrawRecord(param.thisObject, component, intentField)) param.result = true
                    }
                })
                HookLog.i("WalletPowerHooks", "Tap-to-pay screen may turn screen on over lock screen")
            }.onFailure {
                installedHooks.remove(turnOnKey)
                HookLog.w("WalletPowerHooks", "Tap-to-pay screen turn-screen-on hook unavailable", it)
            }
        }
    }

    private fun hookHyperOs(loader: ClassLoader) {
        showQuickDrawWhenLocked(loader)

        // HyperOS 2-4 native route.
        val defaultWalletKey = "wallet:hyperos-default-wallet"
        if (installedHooks.add(defaultWalletKey)) {
            runCatching {
                val target = ModernReflect.findClassIfExists("com.miui.server.input.util.ShortCutActionsUtils", loader)
                if (target == null || target.declaredMethods.none { it.name == "launchDefaultWallet" && it.parameterCount == 0 }) {
                    installedHooks.remove(defaultWalletKey)
                    HookLog.i("WalletPowerHooks", "HyperOS 2+ launchDefaultWallet unavailable on this ROM; using triggerFunction route")
                    return@runCatching
                }
                val contextField = ModernReflect.findField(target, "mContext")
                require(Context::class.java.isAssignableFrom(contextField.type))
                ModernReflect.findAndHookMethod(target, "launchDefaultWallet",
                    object : ModernMethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            if (!FeatureConfig.enabled(FeaturePolicy.WALLET)) return
                            val context = contextField.get(param.thisObject ?: return) as? Context ?: return
                            if (!launchDebounce.tryAcquire(SystemClock.elapsedRealtime())) {
                                param.result = true
                                return
                            }
                            val launched = openGoogleWallet(context, currentUser())
                            if (!launched) launchDebounce.reset()
                            if (launched) param.result = true
                        }
                    },
                )
                HookLog.i("WalletPowerHooks", "Installed HyperOS power key route to Google Wallet")
            }.onFailure {
                installedHooks.remove(defaultWalletKey)
                HookLog.w("WalletPowerHooks", "HyperOS wallet binding unavailable; original behavior retained", it)
            }
        }

        hookMiPay(loader)

        // HyperOS 1.0 / Android 13 (a): enable 300ms double-press delay for launch_QAW_wallet.
        val delayKey = "wallet:hyperos1-delay"
        if (installedHooks.add(delayKey)) {
            runCatching {
                val shortcutManagerClass = ModernReflect.findClassIfExists("com.android.server.policy.MiuiKeyShortcutManager", loader)
                if (shortcutManagerClass == null || shortcutManagerClass.declaredMethods.none { it.name == "needDelayPowerKey" && it.parameterCount == 0 }) {
                    installedHooks.remove(delayKey)
                    HookLog.i("WalletPowerHooks", "MiuiKeyShortcutManager#needDelayPowerKey unavailable on this ROM")
                    return@runCatching
                }
                val getFunction = ModernReflect.findMethodExact(shortcutManagerClass, "getFunction", arrayOf(String::class.java))
                ModernReflect.findAndHookMethod(shortcutManagerClass, "needDelayPowerKey",
                    object : ModernMethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val stockResult = param.result == true
                            if (stockResult) return
                            val enabled = FeatureConfig.enabled(FeaturePolicy.WALLET)
                            if (!enabled) return
                            val instance = param.thisObject ?: return
                            val doubleClickFn = runCatching {
                                getFunction.invoke(instance, WalletPowerPolicy.HYPEROS_DOUBLE_CLICK_SETTING) as? String
                            }.getOrNull()
                            if (WalletPowerPolicy.shouldEnableHyperOsDoublePressDelay(enabled, stockResult, doubleClickFn)) {
                                param.result = true
                            }
                        }
                    },
                )
                HookLog.i("WalletPowerHooks", "Installed HyperOS 1.0 double-press power key delay gate")
            }.onFailure {
                installedHooks.remove(delayKey)
                HookLog.w("WalletPowerHooks", "HyperOS 1.0 double-press delay gate unavailable", it)
            }
        }

        // HyperOS 1.0 / Android 13 (b): intercept 5-arg ShortCutActionsUtils#triggerFunction once (covers 4-arg callers too).
        val triggerKey = "wallet:hyperos1-trigger"
        if (installedHooks.add(triggerKey)) {
            runCatching {
                val target = ModernReflect.findClassIfExists("com.miui.server.input.util.ShortCutActionsUtils", loader)
                val paramTypes = arrayOf<Class<*>>(
                    String::class.java,
                    String::class.java,
                    Bundle::class.java,
                    Boolean::class.javaPrimitiveType!!,
                    String::class.java,
                )
                if (target == null || target.declaredMethods.none { it.name == "triggerFunction" && it.parameterTypes.contentEquals(paramTypes) }) {
                    installedHooks.remove(triggerKey)
                    HookLog.i("WalletPowerHooks", "ShortCutActionsUtils#triggerFunction(5-arg) unavailable on this ROM")
                    return@runCatching
                }
                val contextField = ModernReflect.findField(target, "mContext")
                require(Context::class.java.isAssignableFrom(contextField.type))
                val powerManagerField = runCatching { ModernReflect.findField(target, "mPowerManager") }.getOrNull()
                ModernReflect.findAndHookMethod(
                    target,
                    "triggerFunction",
                    String::class.java,
                    String::class.java,
                    Bundle::class.java,
                    Boolean::class.javaPrimitiveType!!,
                    String::class.java,
                    object : ModernMethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            val function = param.args.getOrNull(0) as? String
                            if (!WalletPowerPolicy.shouldInterceptTriggerFunction(FeatureConfig.enabled(FeaturePolicy.WALLET), function)) {
                                return
                            }
                            val self = param.thisObject ?: return
                            val context = contextField.get(self) as? Context ?: return
                            if (!launchDebounce.tryAcquire(SystemClock.elapsedRealtime())) {
                                param.result = true
                                return
                            }
                            val shortcutPowerManager = runCatching { powerManagerField?.get(self) as? PowerManager }.getOrNull()
                            wakeScreenIfNeeded(context, shortcutPowerManager)
                            val launched = openGoogleWallet(context, currentUser())
                            if (!launched) launchDebounce.reset()
                            param.result = launched
                        }
                    },
                )
                HookLog.i("WalletPowerHooks", "Installed HyperOS 1.0 triggerFunction route to Google Wallet")
            }.onFailure {
                installedHooks.remove(triggerKey)
                HookLog.w("WalletPowerHooks", "HyperOS 1.0 triggerFunction route unavailable", it)
            }
        }

        // HyperOS 1.0 / Android 13 (c): screen-off double-press guard in BaseMiuiPhoneWindowManager#interceptPowerKey.
        val screenOffKey = "wallet:hyperos1-screen-off"
        if (installedHooks.add(screenOffKey)) {
            runCatching {
                val policyClass = ModernReflect.findClassIfExists("com.android.server.policy.BaseMiuiPhoneWindowManager", loader)
                val interceptParamTypes = arrayOf<Class<*>>(KeyEvent::class.java, Boolean::class.javaPrimitiveType!!)
                if (policyClass == null || policyClass.declaredMethods.none {
                        it.name == "interceptPowerKey" && it.parameterTypes.contentEquals(interceptParamTypes)
                    }) {
                    installedHooks.remove(screenOffKey)
                    HookLog.i("WalletPowerHooks", "BaseMiuiPhoneWindowManager#interceptPowerKey unavailable on this ROM")
                    return@runCatching
                }
                val pressCountField = ModernReflect.findField(policyClass, "mPressPowerKeyCount")
                val shortcutManagerField = ModernReflect.findField(policyClass, "mMiuiKeyShortcutManager")
                val handlerField = ModernReflect.findField(policyClass, "mHandler")
                val doubleClickRunnableField = ModernReflect.findField(policyClass, "mDoubleClickPowerRunnable")
                val shortcutClass = ModernReflect.findClass("com.android.server.policy.MiuiKeyShortcutManager", loader)
                val getFunction = ModernReflect.findMethodExact(shortcutClass, "getFunction", arrayOf(String::class.java))
                ModernReflect.findAndHookMethod(
                    policyClass,
                    "interceptPowerKey",
                    KeyEvent::class.java,
                    Boolean::class.javaPrimitiveType!!,
                    object : ModernMethodHook() {
                        override fun afterHookedMethod(param: MethodHookParam) {
                            val isScreenOn = param.args.getOrNull(1) as? Boolean ?: return
                            // Screen-on presses are already dispatched by stock BaseMiuiPhoneWindowManager once needDelayPowerKey() is true.
                            if (isScreenOn) return
                            val enabled = FeatureConfig.enabled(FeaturePolicy.WALLET)
                            if (!enabled) return
                            val event = param.args.getOrNull(0) as? KeyEvent ?: return
                            val instance = param.thisObject ?: return
                            val pressCount = pressCountField.getInt(instance)
                            val shortcutManager = shortcutManagerField.get(instance) ?: return
                            val doubleClickFn = runCatching {
                                getFunction.invoke(shortcutManager, WalletPowerPolicy.HYPEROS_DOUBLE_CLICK_SETTING) as? String
                            }.getOrNull()
                            if (!WalletPowerPolicy.shouldHandleScreenOffDoublePress(
                                    enabled,
                                    isScreenOn,
                                    event.action,
                                    event.keyCode,
                                    pressCount,
                                    doubleClickFn,
                                )
                            ) {
                                return
                            }
                            val handler = handlerField.get(instance) as? Handler ?: return
                            val runnable = doubleClickRunnableField.get(instance) as? Runnable ?: return
                            handler.removeCallbacks(runnable)
                            handler.post(runnable)
                        }
                    },
                )
                HookLog.i("WalletPowerHooks", "Installed HyperOS 1.0 screen-off power double-press guard")
            }.onFailure {
                installedHooks.remove(screenOffKey)
                HookLog.w("WalletPowerHooks", "HyperOS 1.0 screen-off double-press guard unavailable", it)
            }
        }
    }

    /**
     * HyperOS 3 (and a power key left on Xiaomi's Smart Cards) opens com.miui.tsmclient through
     * launchMiPay instead. While the Wallet switch is on, a double press opens Google Wallet there
     * too; other shortcuts that open Smart Cards are left alone.
     */
    private fun hookMiPay(loader: ClassLoader) {
        val key = "wallet:hyperos-mipay"
        if (!installedHooks.add(key)) return
        runCatching {
            val target = ModernReflect.findClassIfExists("com.miui.server.input.util.ShortCutActionsUtils", loader)
            val method = target?.declaredMethods?.firstOrNull {
                it.name == "launchMiPay" && it.parameterTypes.contentEquals(arrayOf<Class<*>>(String::class.java))
            }
            if (target == null || method == null || method.returnType != Boolean::class.javaPrimitiveType) {
                installedHooks.remove(key)
                HookLog.i("WalletPowerHooks", "Smart Cards launchMiPay unavailable on this ROM; skipping")
                return@runCatching
            }
            val contextField = ModernReflect.findField(target, "mContext")
            require(Context::class.java.isAssignableFrom(contextField.type))
            ModernReflect.findAndHookMethod(target, "launchMiPay", String::class.java,
                object : ModernMethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!FeatureConfig.enabled(FeaturePolicy.WALLET)) return
                        if (param.args.firstOrNull() != WalletPowerPolicy.HYPEROS_DOUBLE_CLICK_SETTING) return
                        val context = contextField.get(param.thisObject ?: return) as? Context ?: return
                        if (!launchDebounce.tryAcquire(SystemClock.elapsedRealtime())) {
                            param.result = true
                            return
                        }
                        val launched = openGoogleWallet(context, currentUser())
                        if (!launched) launchDebounce.reset()
                        if (launched) param.result = true
                    }
                },
            )
            HookLog.i("WalletPowerHooks", "Smart Cards power key route goes to Google Wallet")
        }.onFailure {
            installedHooks.remove(key)
            HookLog.w("WalletPowerHooks", "Smart Cards power key route unavailable; original behavior retained", it)
        }
    }

    /**
     * With the wallet picked for the power key, Android's own gesture service hands the double
     * press to SystemUI, which looks for the same missing quick access wallet. Open Google Wallet.
     */
    /** XGoogle's lock screen Wallet shortcut asks SystemUI to open Wallet. */
    const val SHOW_WALLET = "io.github.leekin2.xgoogle.SHOW_WALLET"

    /**
     * HyperOS asks before one app opens another ("chain start"), and over the lock screen that
     * question stays hidden, so the shortcut seemed to do nothing. SystemUI opens Wallet as for a
     * double press of the power key.
     */
    private fun listenForShortcut() {
        val key = "wallet:shortcut-receiver"
        if (!installedHooks.add(key)) return
        mainHandler.post {
            runCatching {
                val app = currentApplicationMethod.invoke(null) as Context
                app.registerReceiver(object : BroadcastReceiver() {
                    override fun onReceive(c: Context, intent: Intent) {
                        resultCode = if (FeatureConfig.enabled(FeaturePolicy.WALLET) && openGoogleWallet(c, currentUser())) 1 else 0
                    }
                }, IntentFilter(SHOW_WALLET), AssistantShortcutReceiver.PERMISSION, null, Context.RECEIVER_EXPORTED)
            }.onFailure {
                installedHooks.remove(key)
                HookLog.w("WalletPowerHooks", "Wallet shortcut receiver unavailable", it)
            }
        }
    }

    fun hookSystemUi(loader: ClassLoader) {
        listenForShortcut()
        if (!AndroidVersionCompat.isAtLeastVanillaIceCream()) {
            HookLog.i("WalletPowerHooks", "SystemUI wallet gesture hook skipped on API ${Build.VERSION.SDK_INT} (API 35+ only)")
            return
        }
        val key = "wallet:systemui-gesture"
        if (!installedHooks.add(key)) return
        runCatching {
            val target = ModernReflect.findClass("com.android.systemui.statusbar.phone.CentralSurfacesCommandQueueCallbacks", loader)
            ModernReflect.findAndHookMethod(target, "onWalletLaunchGestureDetected",
                object : ModernMethodHook() {
                    override fun beforeHookedMethod(param: MethodHookParam) {
                        if (!FeatureConfig.enabled(FeaturePolicy.WALLET)) return
                        val context = runCatching { currentApplicationMethod.invoke(null) as? Context }.getOrNull() ?: return
                        if (openGoogleWallet(context, currentUser())) param.result = null
                    }
                },
            )
            HookLog.i("WalletPowerHooks", "Installed SystemUI wallet gesture route to Google Wallet")
        }.onFailure {
            installedHooks.remove(key)
            HookLog.w("WalletPowerHooks", "SystemUI wallet binding unavailable; original behavior retained", it)
        }
    }
}

package io.github.leekin2.xsecurity;

import android.content.Context;
import android.content.res.Resources;
import android.util.SparseArray;
import android.util.TypedValue;
import android.view.View;
import android.widget.ImageView;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Global-ROM VoLTE / VoNR status bar icons on a China HyperOS build.
 * Supports both HyperOS 2-4 / API 34+ (getStatusBarVolteType + MiuiMobileIconBinder)
 * and HyperOS 1.0 / API 33 (getVolteResId/getVonrResId + MiuiStatusBarSignalPolicy +
 * StatusBarMobileView + HDController).
 */
final class ImsIconHooks {
    private static final String PKG = "com.android.systemui";
    private static final String POLICY = "com.android.systemui.MiuiOperatorCustomizedPolicy";
    private static final String BINDER = "com.android.systemui.statusbar.pipeline.mobile.ui.binder.MiuiMobileIconBinder$bind$1$1$10";
    private static final String VIEW_MODEL = "com.android.systemui.statusbar.pipeline.mobile.ui.viewmodel.MiuiMobileIconViewModel";
    private static final String SIGNAL_POLICY = "com.android.systemui.statusbar.phone.MiuiStatusBarSignalPolicy";
    private static final String MOBILE_VIEW = "com.android.systemui.statusbar.StatusBarMobileView";
    private static final String ICON_STATE = "com.android.systemui.statusbar.phone.StatusBarSignalPolicy$MobileIconState";
    private static final String HD_CONTROLLER = "com.android.systemui.statusbar.policy.HDController";
    private static final String CONTROL_CENTER = "com.android.systemui.controlcenter.ControlCenter";

    private final Hooks hooks;
    private final ClassLoader loader;

    ImsIconHooks(Hooks hooks, ClassLoader loader) { this.hooks = hooks; this.loader = loader; }

    void install() {
        if (!Features.enabled(Features.IMS_ICONS)) return;
        try { hookStockSignalTheme(); }
        catch (Throwable failure) { hooks.error("IMS icons: stock signal theme override unavailable", failure); }
        try {
            if (isInternationalBuild(loader)) {
                hooks.info("IMS icons: global build, nothing to change");
                return;
            }
        } catch (Throwable failure) {
            hooks.error("IMS icons: region unknown; original icons kept", failure);
            return;
        }
        if (hasModernPipeline()) {
            try { hookDrawables(); }
            catch (Throwable failure) { hooks.error("IMS icons: drawables unavailable; original icons kept", failure); }
            try { hookVisibility(); }
            catch (Throwable failure) { hooks.error("IMS icons: visibility unavailable; original icons kept", failure); }
        } else {
            try { hookLegacyDrawables(); }
            catch (Throwable failure) { hooks.error("IMS icons: legacy drawables unavailable; original icons kept", failure); }
            try { hookLegacyVisibility(); }
            catch (Throwable failure) { hooks.error("IMS icons: legacy visibility unavailable; original icons kept", failure); }
        }
    }

    /** Lifts ControlCenter's !IS_INTERNATIONAL_BUILD gate when DATA_USAGE is enabled on a Global ROM. */
    static void installDataUsageHelper(Hooks hooks, ClassLoader loader) {
        if (!Features.enabled(Features.DATA_USAGE)) return;
        try {
            if (!isInternationalBuild(loader)) return;
            Class<?> cc = Class.forName(CONTROL_CENTER, false, loader);
            Method add = cc.getDeclaredMethod("addControlPanelWindow");
            Field windowField = findField(cc, "windowView");
            Field dataField = findField(cc, "dataUsageInfoController");
            Method showDataUsage = windowField.getType().getMethod("showDataUsage");
            Method setListening = dataField.getType().getMethod("setListening", boolean.class);
            hooks.install(add, chain -> {
                Object result = chain.proceed();
                Object self = chain.getThisObject();
                Object window = windowField.get(self);
                Object controller = dataField.get(self);
                if (window != null && controller != null && Boolean.TRUE.equals(showDataUsage.invoke(window))) {
                    setListening.invoke(controller, true);
                }
                return result;
            });
            hooks.info("IMS/SystemUI: Global Control Center data usage helper ready");
        } catch (Throwable failure) {
            hooks.error("IMS/SystemUI: Global Control Center data usage helper unavailable", failure);
        }
    }

    private static boolean isInternationalBuild(ClassLoader loader) throws ReflectiveOperationException {
        try {
            return Class.forName("miui.os.Build", false, loader).getField("IS_INTERNATIONAL_BUILD").getBoolean(null);
        } catch (ReflectiveOperationException first) {
            return Class.forName("miuix.os.Build", false, loader).getField("IS_INTERNATIONAL_BUILD").getBoolean(null);
        }
    }

    private boolean hasModernPipeline() {
        try {
            Class<?> policy = Class.forName(POLICY, false, loader);
            policy.getDeclaredMethod("getStatusBarVolteType", int.class);
            Class.forName(BINDER, false, loader);
            return true;
        } catch (ReflectiveOperationException missing) {
            return false;
        }
    }

    /** Global branch of getMiuiOperatorConfig: volteResId / vonrResId by the carrier's drawable type (HyperOS 2-4). */
    private void hookDrawables() throws Exception {
        Class<?> policy = Class.forName(POLICY, false, loader);
        Method config = policy.getDeclaredMethod("getMiuiOperatorConfig", int.class);
        Method type = policy.getDeclaredMethod("getStatusBarVolteType", int.class);
        type.setAccessible(true);
        Field context = field(policy, "mContext");
        final Field[] resFields = new Field[2];
        hooks.install(config, chain -> {
            Object result = chain.proceed();
            if (result == null) return null;
            Context ctx = (Context) context.get(chain.getThisObject());
            if (ctx == null) return result;
            int slot = (Integer) chain.getArg(0);
            int kind = (Integer) type.invoke(chain.getThisObject(), slot);
            int volte = drawable(ctx, volteName(kind));
            int vonr = drawable(ctx, vonrName(kind));
            if (volte != 0 && vonr != 0) {
                Field volteField = resFields[0];
                Field vonrField = resFields[1];
                if (volteField == null || vonrField == null) {
                    volteField = field(result.getClass(), "volteResId");
                    vonrField = field(result.getClass(), "vonrResId");
                    resFields[0] = volteField;
                    resFields[1] = vonrField;
                }
                volteField.setInt(result, volte);
                vonrField.setInt(result, vonr);
            }
            return result;
        });
        hooks.info("IMS icons: global Vo/LTE and Vo/NR drawables ready");
    }

    /** HyperOS 1.0 / API 33: MiuiOperatorCustomizedPolicy#getVolteResId(int) and getVonrResId(int). */
    private void hookLegacyDrawables() throws Exception {
        Class<?> policy = Class.forName(POLICY, false, loader);
        Method getVolteResId = policy.getDeclaredMethod("getVolteResId", int.class);
        Method getVonrResId = policy.getDeclaredMethod("getVonrResId", int.class);
        Method transformVolte = policy.getDeclaredMethod("transformVolteDrawableId", int.class);
        Method transformVonr = policy.getDeclaredMethod("transformVonrDrawableId", int.class);
        Method getConfig = policy.getDeclaredMethod("getMiuiOperatorConfig", int.class);
        Field contextField = field(policy, "mContext");
        Field noMccField = optionalField(policy, "mNoMccMncResources");
        Field mccArrayField = optionalField(policy, "mMccMncResouresArray");

        hooks.install(getVolteResId, chain -> {
            Object self = chain.getThisObject();
            int slot = (Integer) chain.getArg(0);
            Context ctx = (Context) contextField.get(self);
            int kind = resolveLegacyVolteType(ctx, self, noMccField, mccArrayField, slot);
            int id = (Integer) transformVolte.invoke(self, kind);
            if (id != 0) return id;
            int byName = drawable(ctx, volteName(kind));
            return byName != 0 ? byName : chain.proceed();
        });

        hooks.install(getVonrResId, chain -> {
            Object self = chain.getThisObject();
            int slot = (Integer) chain.getArg(0);
            Context ctx = (Context) contextField.get(self);
            int kind = resolveLegacyVolteType(ctx, self, noMccField, mccArrayField, slot);
            int id = (Integer) transformVonr.invoke(self, kind);
            if (id != 0) return id;
            int byName = drawable(ctx, vonrName(kind));
            return byName != 0 ? byName : chain.proceed();
        });

        // Ensure cached MiuiOperatorConfig entries created before hook init also get global drawables.
        hooks.install(getConfig, chain -> {
            Object cfg = chain.proceed();
            if (cfg == null) return null;
            Object self = chain.getThisObject();
            int slot = (Integer) chain.getArg(0);
            Context ctx = (Context) contextField.get(self);
            int hdBig = drawable(ctx, "stat_sys_signal_hd_big");
            int kind = resolveLegacyVolteType(ctx, self, noMccField, mccArrayField, slot);
            if (kind != 4 && hdBig != 0) {
                Field volteField = field(cfg.getClass(), "volteResId");
                Field vonrField = field(cfg.getClass(), "vonrResId");
                if (volteField.getInt(cfg) == hdBig) {
                    int volte = (Integer) transformVolte.invoke(self, kind);
                    if (volte != 0) volteField.setInt(cfg, volte);
                }
                if (vonrField.getInt(cfg) == hdBig) {
                    int vonr = (Integer) transformVonr.invoke(self, kind);
                    if (vonr != 0) vonrField.setInt(cfg, vonr);
                }
            }
            return cfg;
        });

        hooks.info("IMS icons: legacy (API 33) global Vo/LTE and Vo/NR drawables ready");
    }

    private static int resolveLegacyVolteType(Context ctx, Object policy, Field noMccField,
            Field mccArrayField, int slot) {
        if (ctx == null) return 0;
        try {
            int customId = ctx.getResources().getIdentifier("customized_status_bar_volte_drawable_type", "integer", PKG);
            int slotResId = ctx.getResources().getIdentifier("status_bar_volte_drawable_type", "integer", PKG);
            Resources baseRes = noMccField == null ? null : (Resources) noMccField.get(policy);
            int customType = (baseRes != null && customId != 0) ? baseRes.getInteger(customId) : -1;
            int slotType = -1;
            if (customType == -1 && mccArrayField != null && slotResId != 0) {
                Object arrObj = mccArrayField.get(policy);
                if (arrObj instanceof SparseArray<?> arr && arr.get(slot) instanceof Resources r) {
                    slotType = r.getInteger(slotResId);
                }
            }
            return NetworkHookPolicy.resolveLegacyVolteType(customType, slotType);
        } catch (Throwable ignored) {
            return 0;
        }
    }

    /** HyperOS 1.0 / API 33 visibility: StatusBarMobileView + MiuiStatusBarSignalPolicy + HDController. */
    private void hookLegacyVisibility() throws Exception {
        Class<?> stateCls = Class.forName(ICON_STATE, false, loader);
        Field showNewHdField = field(stateCls, "showNewHD");
        Field volteField = field(stateCls, "volte");
        Field hideVolteField = field(stateCls, "hideVolte");
        Field roamingField = field(stateCls, "roaming");
        Field wifiField = field(stateCls, "wifiAvailable");
        Field showOnWifiDripField = optionalField(stateCls, "showVolteWhenWifiOnAndDripEnd");

        Class<?> signalPolicy = Class.forName(SIGNAL_POLICY, false, loader);
        Field mobileStatesField = findField(signalPolicy, "mMobileStates");
        for (Method m : signalPolicy.getDeclaredMethods()) {
            String name = m.getName();
            if ("setMobileDataIndicators".equals(name) || "setSubs".equals(name)) {
                hooks.install(m, chain -> {
                    Object result = chain.proceed();
                    Object list = mobileStatesField.get(chain.getThisObject());
                    if (list instanceof List<?> states) {
                        for (Object s : states) {
                            if (s != null && stateCls.isInstance(s)) showNewHdField.setBoolean(s, false);
                        }
                    }
                    return result;
                });
            }
        }

        Class<?> hdController = Class.forName(HD_CONTROLLER, false, loader);
        Method hdVisible = hdController.getDeclaredMethod("isVisible");
        hooks.constant(hdVisible, false);

        Class<?> mobileView = Class.forName(MOBILE_VIEW, false, loader);
        Field mVolte = field(mobileView, "mVolte");
        Field mSmallHd = field(mobileView, "mSmallHd");
        Field mSmallRoaming = field(mobileView, "mSmallRoaming");
        Field mMobileRoaming = field(mobileView, "mMobileRoaming");
        Field mDripEnd = optionalField(mobileView, "mDripEnd");

        for (String methodName : new String[]{"initViewState", "updateState"}) {
            Method target = mobileView.getDeclaredMethod(methodName, stateCls);
            hooks.install(target, chain -> {
                Object state = chain.getArg(0);
                if (state != null) showNewHdField.setBoolean(state, false);
                Object result = chain.proceed();
                if (state != null) {
                    Object self = chain.getThisObject();
                    applyLegacyGlobalVisibility(
                            (ImageView) mSmallRoaming.get(self),
                            (ImageView) mSmallHd.get(self),
                            (ImageView) mMobileRoaming.get(self),
                            (ImageView) mVolte.get(self),
                            roamingField.getBoolean(state),
                            volteField.getBoolean(state),
                            hideVolteField.getBoolean(state),
                            mDripEnd != null && mDripEnd.getBoolean(self),
                            wifiField.getBoolean(state),
                            showOnWifiDripField != null && showOnWifiDripField.getBoolean(state));
                }
                return result;
            });
        }
        hooks.info("IMS icons: legacy (API 33) global VoLTE visibility ready");
    }

    /**
     * Bypasses third-party MIUI/HyperOS theme overrides for SystemUI mobile signal bars and 4G/5G
     * data icons while preserving all other applied theme elements across every launcher.
     */
    private void hookStockSignalTheme() throws Exception {
        Class<?> implCls = Class.forName("android.content.res.MiuiResourcesImpl", false, loader);
        Field pkgField = optionalField(implCls, "mPackageName");
        AtomicBoolean loggedFirstBypass = new AtomicBoolean(false);

        Method loadOverlayDrawable = null;
        for (Method m : implCls.getDeclaredMethods()) {
            if ("loadOverlayDrawable".equals(m.getName())) {
                Class<?>[] params = m.getParameterTypes();
                if (params.length == 3 && params[1] == TypedValue.class && params[2] == int.class) {
                    loadOverlayDrawable = m;
                    break;
                }
            }
        }
        if (loadOverlayDrawable != null) {
            hooks.install(loadOverlayDrawable, chain -> {
                if (!isSystemUiResources(pkgField, chain.getThisObject())) return chain.proceed();
                Object wrapper = chain.getArg(0);
                TypedValue tv = (TypedValue) chain.getArg(1);
                int id = (Integer) chain.getArg(2);
                String entryName = tv != null ? NetworkHookPolicy.extractResourceEntryName(tv.string) : null;
                if (entryName == null && wrapper instanceof Resources res && id != 0) {
                    try { entryName = res.getResourceEntryName(id); }
                    catch (Throwable ignored) { }
                }
                if (NetworkHookPolicy.isStockSignalOrDataDrawable(entryName)) {
                    if (loggedFirstBypass.compareAndSet(false, true)) {
                        hooks.info("IMS icons: restored stock HyperOS signal/4G/5G drawable (" + entryName + ")");
                    }
                    return null;
                }
                return chain.proceed();
            });
        }

        try {
            Class<?> optionCls = Class.forName("android.content.res.MiuiResources$ThemeFileInfoOption", false, loader);
            Method getThemeFile = implCls.getDeclaredMethod("getThemeFile", optionCls);
            Field pathField = field(optionCls, "inResourcePath");
            hooks.install(getThemeFile, chain -> {
                if (!isSystemUiResources(pkgField, chain.getThisObject())) return chain.proceed();
                Object option = chain.getArg(0);
                String entryName = option == null ? null
                        : NetworkHookPolicy.extractResourceEntryName((CharSequence) pathField.get(option));
                if (NetworkHookPolicy.isStockSignalOrDataDrawable(entryName)) {
                    return Boolean.FALSE;
                }
                return chain.proceed();
            });
        } catch (ReflectiveOperationException ignored) { }

        try {
            Method getThemeInt = implCls.getDeclaredMethod("getThemeInt", int.class);
            Method getEntryName = findMethod(implCls, "getResourceEntryName", int.class);
            ConcurrentHashMap<Integer, Boolean> valueCache = new ConcurrentHashMap<>();
            hooks.install(getThemeInt, chain -> {
                if (!isSystemUiResources(pkgField, chain.getThisObject())) return chain.proceed();
                int id = (Integer) chain.getArg(0);
                Object self = chain.getThisObject();
                Boolean match = valueCache.computeIfAbsent(id, resId -> {
                    try {
                        String name = (String) getEntryName.invoke(self, resId);
                        return NetworkHookPolicy.isStockSignalOrDataThemeValue(name);
                    } catch (Throwable ignored) {
                        return Boolean.FALSE;
                    }
                });
                return Boolean.TRUE.equals(match) ? null : chain.proceed();
            });
        } catch (ReflectiveOperationException ignored) { }

        hooks.info("IMS icons: stock HyperOS signal & 4G/5G theme override ready");
    }

    private static boolean isSystemUiResources(Field pkgField, Object impl) {
        if (pkgField == null || impl == null) return true;
        try {
            Object pkg = pkgField.get(impl);
            return pkg == null || PKG.equals(pkg);
        } catch (Throwable ignored) {
            return true;
        }
    }

    private static Method findMethod(Class<?> owner, String name, Class<?>... params) throws NoSuchMethodException {
        for (Class<?> cur = owner; cur != null; cur = cur.getSuperclass()) {
            try {
                Method m = cur.getDeclaredMethod(name, params);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException ignored) { }
        }
        throw new NoSuchMethodException(owner.getName() + "." + name);
    }

    private static void applyLegacyGlobalVisibility(ImageView smallRoaming, ImageView smallHd,
            ImageView mobileRoaming, ImageView volteView, boolean roaming, boolean volte,
            boolean hideVolte, boolean dripEnd, boolean wifiAvailable, boolean showVolteWhenWifiOnAndDripEnd) {
        if (smallRoaming != null) smallRoaming.setVisibility(View.GONE);
        if (smallHd != null) smallHd.setVisibility(View.GONE);
        if (mobileRoaming != null) mobileRoaming.setVisibility(roaming ? View.VISIBLE : View.GONE);
        if (volteView != null) {
            boolean show = legacyVolteVisible(volte, hideVolte, dripEnd, wifiAvailable, showVolteWhenWifiOnAndDripEnd);
            volteView.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }

    /** Exact global-ROM StatusBarMobileView VoLTE visibility policy. */
    static boolean legacyVolteVisible(boolean volte, boolean hideVolte, boolean dripEnd,
            boolean wifiAvailable, boolean showVolteWhenWifiOnAndDripEnd) {
        return NetworkHookPolicy.legacyVolteVisible(volte, hideVolte, dripEnd, wifiAvailable, showVolteWhenWifiOnAndDripEnd);
    }

    static String volteName(int kind) {
        return NetworkHookPolicy.volteDrawableName(kind);
    }

    static String vonrName(int kind) {
        return NetworkHookPolicy.vonrDrawableName(kind);
    }

    private static int drawable(Context context, String name) {
        // R8 inlined SystemUI's R class, so resolve by name.
        return context.getResources().getIdentifier(name, "drawable", PKG);
    }

    /**
     * The binder coroutine runs, on global only (HyperOS 2-4 / API 34+):
     *   collectLatest(combine(flowCombine(vm.volteVisibleGlobal, dripEnd, $1), vm.satelliteVisible, vm.isVisible, $2), $3)
     */
    private void hookVisibility() throws Exception {
        Class<?> binder = Class.forName(BINDER, false, loader);
        Class<?> flow = type("kotlinx.coroutines.flow.Flow");
        Class<?> continuation = type("kotlin.coroutines.Continuation");
        Class<?> vm = type(VIEW_MODEL);
        Field model = field(binder, "$miuiVM");
        Field drip = field(binder, "$dripEndFlow");
        Field group = field(binder, "$mobileGroup");
        Field volte = field(binder, "$volte");
        Field label = field(binder, "label");
        if (volte.getType() != ImageView.class) throw new IllegalStateException("Unknown VoLTE view type");
        Class<?> wifiRule = type(BINDER + "$1");
        Class<?> satelliteRule = type(BINDER + "$2");
        Constructor<?> collector = type(BINDER + "$3").getDeclaredConstructor(group.getType(), ImageView.class, continuation);
        collector.setAccessible(true);
        // R8 dropped the lambdas' forwarding constructors; call SuspendLambda(arity, null) on them.
        Constructor<?> lambda = type("kotlin.coroutines.jvm.internal.SuspendLambda").getDeclaredConstructor(int.class, continuation);
        Class<?> flowKt = type("kotlinx.coroutines.flow.FlowKt");
        Method flowCombine = flowKt.getMethod("flowCombine", flow, flow, type("kotlin.jvm.functions.Function3"));
        Method combine = flowKt.getMethod("combine", flow, flow, flow, type("kotlin.jvm.functions.Function4"));
        Method collectLatest = flowKt.getMethod("collectLatest", flow, type("kotlin.jvm.functions.Function2"), continuation);
        Method visibleGlobal = vm.getMethod("getVolteVisibleGlobal");
        Method satellite = vm.getMethod("getSatelliteVisible");
        Method visible = vm.getMethod("isVisible");
        group.getType().getMethod("setChildVisible", View.class, boolean.class);
        Method throwOnFailure = type("kotlin.ResultKt").getMethod("throwOnFailure", Object.class);
        Object suspended = type("kotlin.coroutines.intrinsics.CoroutineSingletons").getField("COROUTINE_SUSPENDED").get(null);
        Object unit = type("kotlin.Unit").getField("INSTANCE").get(null);
        Method invoke = binder.getDeclaredMethod("invokeSuspend", Object.class);
        hooks.install(invoke, chain -> {
            Object self = chain.getThisObject();
            int state = label.getInt(self);
            if (state == 1) {
                call(throwOnFailure, null, chain.getArg(0));
                return unit;
            }
            if (state != 0) return chain.proceed();
            call(throwOnFailure, null, chain.getArg(0));
            Object vmValue = model.get(self);
            Object wifi = call(flowCombine, null, call(visibleGlobal, vmValue), drip.get(self),
                    hooks.newInstanceSpecial(lambda, wifiRule, 3, null));
            Object shown = call(combine, null, wifi, call(satellite, vmValue), call(visible, vmValue),
                    hooks.newInstanceSpecial(lambda, satelliteRule, 4, null));
            Object action = collector.newInstance(group.get(self), volte.get(self), null);
            label.setInt(self, 1);
            Object result = call(collectLatest, null, shown, action, self);
            return result == suspended ? suspended : unit;
        });
        hooks.info("IMS icons: global VoLTE visibility collector ready");
    }

    private Class<?> type(String name) throws ClassNotFoundException { return Class.forName(name, false, loader); }

    private static Field field(Class<?> owner, String name) throws NoSuchFieldException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static Field optionalField(Class<?> owner, String name) {
        try { return field(owner, name); }
        catch (NoSuchFieldException missing) { return null; }
    }

    private static Field findField(Class<?> owner, String name) throws NoSuchFieldException {
        for (Class<?> cur = owner; cur != null; cur = cur.getSuperclass()) {
            try { return field(cur, name); }
            catch (NoSuchFieldException ignored) { }
        }
        throw new NoSuchFieldException(owner.getName() + "." + name);
    }

    private static Object call(Method method, Object target, Object... args) throws Throwable {
        try { return method.invoke(target, args); }
        catch (InvocationTargetException failure) { throw failure.getCause(); }
    }
}

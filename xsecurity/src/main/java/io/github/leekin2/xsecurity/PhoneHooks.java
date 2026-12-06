package io.github.leekin2.xsecurity;

import android.content.Context;
import android.os.PersistableBundle;
import java.lang.reflect.Method;

/**
 * Phone app (com.android.phone). Keeps Xiaomi's own "carrier check disabled" switches for VoLTE
 * and VoWiFi on — the ones its secret codes *#*#86583#*#* and *#*#869434#*#* toggle. With them on,
 * Xiaomi's CarrierConfigLoaderInjector shows "Use VoLTE" and the Wi-Fi calling network preference
 * on the SIM card settings page. Also enables VoNR / 5G carrier-config display keys so
 * FiveGUtils.isVonrSwitchVisiable shows the VoNR menu strictly when hardware supports SA VoNR.
 */
final class PhoneHooks {
    private static final String INJECTOR = "com.android.phone.CarrierConfigLoaderInjector";
    private static final String IMS_UTILS = "com.android.phone.MiuiImsPhoneUtils";
    private static final String PHONE_UTILS = "com.android.phone.MiuiPhoneUtils";

    private final Hooks hooks;
    private final ClassLoader loader;

    PhoneHooks(Hooks hooks, ClassLoader loader) { this.hooks = hooks; this.loader = loader; }

    void install() {
        if (!Features.enabled(Features.SIM_MENUS)) return;
        try {
            Class<?> injector = Class.forName(INJECTOR, false, loader);
            Method volte = injector.getDeclaredMethod("isVolteForceEnabled", Context.class);
            Method vowifi = injector.getDeclaredMethod("isVoWifiForceEnabled", Context.class);
            Class<?> imsUtils = Class.forName(IMS_UTILS, false, loader);
            Method supportBundle = imsUtils.getDeclaredMethod("supportSecretCodeForVolteAndWfc", PersistableBundle.class);
            if (volte.getReturnType() != boolean.class || vowifi.getReturnType() != boolean.class
                    || supportBundle.getReturnType() != boolean.class) {
                throw new IllegalStateException("Unknown phone app methods");
            }
            hooks.constant(volte, true);
            hooks.constant(vowifi, true);
            // Hook all supportSecretCodeForVolteAndWfc overloads ((), (int), (PersistableBundle)).
            for (Method method : imsUtils.getDeclaredMethods()) {
                if (method.getName().equals("supportSecretCodeForVolteAndWfc")
                        && method.getReturnType() == boolean.class) {
                    hooks.constant(method, true);
                } else if (method.getName().equals("hideVolteOptionForOperatorCustimized")
                        && method.getReturnType() == boolean.class) {
                    hooks.constant(method, false);
                }
            }
            hookOptionalPhoneUtils();
            // Small static callers can be JIT-inlined; keep the config pass interpreted and inject VoNR/5G keys.
            for (Method method : injector.getDeclaredMethods()) {
                if (method.getName().equals("updateVoLTECarrierConfig")) {
                    hooks.deoptimize(method);
                    if (method.getParameterCount() == 3
                            && method.getParameterTypes()[1] == PersistableBundle.class) {
                        hooks.install(method, chain -> {
                            Object result = chain.proceed();
                            Object arg = chain.getArg(1);
                            if (arg instanceof PersistableBundle bundle) applyVoNrAnd5gConfig(bundle);
                            return result;
                        });
                    }
                }
            }
            hooks.info("phone: VoLTE / VoWiFi / VoNR SIM menus ready");
        } catch (Throwable failure) {
            hooks.error("phone: SIM menus unavailable; stock settings kept", failure);
        }
    }

    private void hookOptionalPhoneUtils() {
        try {
            Class<?> phoneUtils = Class.forName(PHONE_UTILS, false, loader);
            for (Method method : phoneUtils.getDeclaredMethods()) {
                if (method.getReturnType() != boolean.class) continue;
                String name = method.getName();
                if ("hideVolteUiForH3GCustimized".equals(name)) hooks.constant(method, false);
                else if ("isRegionSupportVoLTE".equals(name)) hooks.constant(method, true);
            }
        } catch (Throwable ignored) {
            // Optional HyperOS 1.0 helpers; absence is non-fatal.
        }
    }

    /**
     * Populates carrier-config keys for 5G and VoNR switch/icon visibility.
     * Never overrides hardware checks (FiveGUtils.isVoNRSupported / isSaSupportSlot).
     */
    static void applyVoNrAnd5gConfig(PersistableBundle bundle) {
        if (bundle == null) return;
        for (java.util.Map.Entry<String, Boolean> entry : NetworkHookPolicy.vonr5gCarrierConfigDefaults().entrySet()) {
            bundle.putBoolean(entry.getKey(), entry.getValue());
        }
    }
}

package io.github.leekin2.xapps.common.compat;

import android.util.Log;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resilient hook installation, reflection, and failure isolation framework.
 * Guarantees that any single hook failure does not compromise other hooks or system stability.
 */
public final class SystemHookCompat {
    private static final String TAG = "XApps-HookCompat";

    public interface HookStep {
        void execute() throws Throwable;
    }

    public enum HookStatus {
        UNINSTALLED,
        SUCCESS,
        FAILED,
        SKIPPED_API_GUARD
    }

    private static final Map<String, HookStatus> sHookRegistry = new ConcurrentHashMap<>();

    /**
     * Executes a hook registration step with safety guards, diagnostic logging, and failure isolation.
     */
    public static boolean executeSafeStep(String hookName, HookStep step) {
        try {
            step.execute();
            sHookRegistry.put(hookName, HookStatus.SUCCESS);
            Log.d(TAG, "Hook installed successfully: " + hookName);
            return true;
        } catch (Throwable t) {
            sHookRegistry.put(hookName, HookStatus.FAILED);
            Log.e(TAG, "Hook failed (gracefully isolated): " + hookName + " - " + t.getMessage(), t);
            return false;
        }
    }

    /**
     * Records a hook skipped due to deliberate Android SDK or platform version guard.
     */
    public static void recordSkipped(String hookName, String reason) {
        sHookRegistry.put(hookName, HookStatus.SKIPPED_API_GUARD);
        Log.i(TAG, "Hook skipped by design [" + hookName + "]: " + reason);
    }

    /**
     * Safely finds a class by trying multiple candidate names until one matches.
     */
    public static Class<?> findFirstMatchingClass(ClassLoader loader, String... candidates) {
        for (String candidate : candidates) {
            try {
                return Class.forName(candidate, false, loader);
            } catch (ClassNotFoundException ignored) {}
        }
        return null;
    }

    /**
     * Safely finds a method by name and parameter types across candidates.
     */
    public static Method findMethodSafely(Class<?> clazz, String methodName, Class<?>... parameterTypes) {
        if (clazz == null) return null;
        try {
            Method m = clazz.getDeclaredMethod(methodName, parameterTypes);
            m.setAccessible(true);
            return m;
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    /**
     * Safely finds a field by name in class hierarchy.
     */
    public static Field findFieldSafely(Class<?> clazz, String fieldName) {
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            try {
                Field f = current.getDeclaredField(fieldName);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
                current = current.getSuperclass();
            }
        }
        return null;
    }

    /** Returns unmodifiable view of hook statuses. */
    public static Map<String, HookStatus> getHookRegistry() {
        return Collections.unmodifiableMap(sHookRegistry);
    }

    private SystemHookCompat() {}
}

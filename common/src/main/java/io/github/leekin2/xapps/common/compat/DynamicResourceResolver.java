package io.github.leekin2.xapps.common.compat;

import android.content.Context;
import android.content.res.Resources;
import android.util.Log;
import android.view.View;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dynamic resource identifier resolver for cross-generation Xiaomi ROMs.
 * Eliminates hardcoded hexadecimal resource IDs and gracefully resolves UI elements
 * across MIUI 13, MIUI 14, HyperOS 1, 2, and 3.
 */
public final class DynamicResourceResolver {
    private static final String TAG = "XApps-ResourceResolver";

    private static final Map<String, Integer> sIdCache = new ConcurrentHashMap<>();

    /**
     * Dynamically resolves a resource ID by name, type, and target package.
     * Caches resolved IDs to prevent repeated reflection or package lookup overhead.
     */
    public static int getIdentifier(Context context, String name, String defType, String defPackage) {
        if (context == null || name == null || defType == null) return 0;
        String pkg = defPackage != null ? defPackage : context.getPackageName();
        String cacheKey = pkg + ":" + defType + "/" + name;

        Integer cached = sIdCache.get(cacheKey);
        if (cached != null) {
            return cached;
        }

        try {
            Resources res = context.getResources();
            int resId = res.getIdentifier(name, defType, pkg);
            if (resId != 0) {
                sIdCache.put(cacheKey, resId);
                return resId;
            }
        } catch (Throwable t) {
            Log.w(TAG, "Failed resolving identifier: " + cacheKey, t);
        }

        return 0;
    }

    /**
     * Resolves the first matching resource ID from a list of candidate names.
     * Useful when resource identifiers were renamed across MIUI / HyperOS generations.
     */
    public static int resolveFirstMatchingId(Context context, String defType, String defPackage, String... candidateNames) {
        if (context == null || candidateNames == null) return 0;
        for (String name : candidateNames) {
            int id = getIdentifier(context, name, defType, defPackage);
            if (id != 0) {
                return id;
            }
        }
        return 0;
    }

    /**
     * Searches a view hierarchy for a child view matching any of the candidate resource names.
     */
    public static View findViewByIdCandidates(View rootView, String defPackage, String... candidateNames) {
        if (rootView == null || candidateNames == null) return null;
        Context context = rootView.getContext();

        for (String name : candidateNames) {
            int id = getIdentifier(context, name, "id", defPackage);
            if (id != 0) {
                View found = rootView.findViewById(id);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    /**
     * Safely retrieves a localized string resource with fallback text if not present in the ROM.
     */
    public static String resolveString(Context context, String name, String defPackage, String fallbackText) {
        if (context == null) return fallbackText;
        int id = getIdentifier(context, name, "string", defPackage);
        if (id != 0) {
            try {
                return context.getString(id);
            } catch (Throwable ignored) {}
        }
        return fallbackText;
    }

    /** Helper for unit testing to clear cached identifiers. */
    public static void clearCache() {
        sIdCache.clear();
    }

    private DynamicResourceResolver() {}
}

package io.github.leekin2.xapps.common.compat;

import java.util.EnumMap;
import java.util.Map;

/**
 * Factory providing the appropriate RomAdapter for a given or detected RomFamily.
 */
public final class RomAdapterFactory {
    private static final Map<RomFamily, RomAdapter> sAdapters = new EnumMap<>(RomFamily.class);

    static {
        sAdapters.put(RomFamily.MIUI_13, new Miui13Adapter());
        sAdapters.put(RomFamily.MIUI_14, new Miui14Adapter());
        sAdapters.put(RomFamily.HYPER_OS_1, new HyperOs1Adapter());
        sAdapters.put(RomFamily.HYPER_OS_2, new HyperOs2Adapter());
        sAdapters.put(RomFamily.HYPER_OS_3, new HyperOs3Adapter());
    }

    /** Returns adapter for current runtime device environment. */
    public static RomAdapter getCurrentAdapter() {
        return getAdapter(RomDetection.getRomFamily());
    }

    /** Returns adapter for specified ROM family. */
    public static RomAdapter getAdapter(RomFamily family) {
        RomAdapter adapter = sAdapters.get(family);
        if (adapter != null) {
            return adapter;
        }
        // Fallback default: HyperOS 1.0 adapter
        return sAdapters.get(RomFamily.HYPER_OS_1);
    }

    private RomAdapterFactory() {}
}

package com.dmzzero.status;

import java.util.Map;
import java.util.function.Predicate;

public final class OptionalMods {
    private static final Map<String, String> PACKAGES = Map.of(
            "com.chaosthedude.explorerscompass.", "explorerscompass",
            "com.dmzrevamp.", "dmzrevamp",
            "com.yami.dmzsparking.", "dmzsparking",
            "net.blay09.mods.waystones.", "waystones",
            "net.p3pp3rf1y.sophisticatedcore.", "sophisticatedcore");

    private OptionalMods() {
    }

    public static String owner(String className) {
        for (Map.Entry<String, String> e : PACKAGES.entrySet()) if (className.startsWith(e.getKey())) return e.getValue();
        return null;
    }

    public static boolean missing(String className, Predicate<String> installed) {
        String owner = owner(className);
        return owner != null && !installed.test(owner);
    }
}

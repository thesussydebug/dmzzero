package com.dmzzero.sense;

import java.util.Locale;
import java.util.regex.Pattern;

public final class CreatureKi {
    private static final Pattern ANDROID = Pattern.compile("(^|_)(super_)?a\\d+($|_)");

    private CreatureKi() {
    }

    public static boolean hidden(String namespace, String path) {
        if (path == null) return false;
        String p = path.toLowerCase(Locale.ROOT);
        return p.contains("android") || p.contains("robot") || p.contains("gero") || ANDROID.matcher(p).find();
    }

    public static boolean arrival(String namespace, String path) {
        if (!"dragonminez".equals(namespace) || path == null) return false;
        return (path.startsWith("saga_") || path.startsWith("worldboss_")) && !hidden(namespace, path);
    }
}

package com.dmzzero.settings;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ServerProfile {
    public static final String SINGLEPLAYER = "singleplayer";
    public static final Set<String> EXCLUDED = Set.of("menus.perServer");
    private static final String DEFAULT_PORT = ":25565";
    private static final int MAX_KEY = 64;

    private ServerProfile() {
    }

    public static String key(String address, boolean lan) {
        String a = address == null ? "" : address.trim().toLowerCase(Locale.ROOT);
        int port = a.lastIndexOf(':');
        if (lan && port > 0 && a.indexOf(']') < port) a = a.substring(0, port);
        if (a.endsWith(DEFAULT_PORT)) a = a.substring(0, a.length() - DEFAULT_PORT.length());
        String safe = a.replaceAll("[^a-z0-9._-]", "_");
        if (safe.length() > MAX_KEY) safe = safe.substring(0, MAX_KEY);
        return safe.isEmpty() || safe.equals(SINGLEPLAYER) ? "server" : safe;
    }

    public static List<String> lines(Map<String, ?> values) {
        List<String> out = new ArrayList<>();
        values.forEach((path, value) -> {
            String text = text(value);
            if (text != null && !EXCLUDED.contains(path)) out.add(path + "=" + text);
        });
        return out;
    }

    public static Map<String, String> parse(List<String> lines) {
        Map<String, String> out = new LinkedHashMap<>();
        for (String line : lines) {
            int eq = line.indexOf('=');
            if (eq <= 0 || line.startsWith("#")) continue;
            out.put(line.substring(0, eq).trim(), line.substring(eq + 1));
        }
        return out;
    }

    public static Object value(String text, Class<?> type, Object min, Object max) {
        if (text == null) return null;
        if (type == Boolean.class) return text.equals("true") ? Boolean.TRUE : text.equals("false") ? Boolean.FALSE : null;
        if (type == String.class) return text;
        if (Enum.class.isAssignableFrom(type)) {
            Class<?> declared = type.isEnum() ? type : type.getSuperclass();
            for (Object constant : declared.getEnumConstants()) {
                if (((Enum<?>) constant).name().equals(text)) return constant;
            }
            return null;
        }
        return SettingsText.parse(text, type, min, max);
    }

    private static String text(Object value) {
        if (value instanceof Enum<?> e) return e.name();
        if (value instanceof Boolean || value instanceof Number) return SettingsText.show(value);
        if (value instanceof String s && s.indexOf('\n') < 0 && s.indexOf('\r') < 0) return s;
        return null;
    }
}

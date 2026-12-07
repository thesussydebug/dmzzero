package com.dmzzero.punch;

import com.dmzzero.callout.CalloutMath;

import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

public final class PunchChampionMath {
    public static final double MAX_DAMAGE = 1e15;
    public static final int MAX_NAME = 32;
    private static final int MAX_KEY = 128;
    private static final Pattern TYPE = Pattern.compile("[a-z][a-z_]{0,23}");

    private PunchChampionMath() {
    }

    public record Champion(double damage, UUID player, String name, String technique, String type) {
    }

    public enum Shape {
        FULL, TYPE_ONLY, TECHNIQUE_ONLY, PLAIN;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static boolean valid(double damage) {
        return Double.isFinite(damage) && damage > 0 && damage <= MAX_DAMAGE;
    }

    public static boolean beats(Champion current, double damage) {
        return valid(damage) && (current == null || damage > current.damage());
    }

    public static Champion foldIn(Champion current, UUID player, String name, double best) {
        return beats(current, best) ? new Champion(best, player, name(name), "", "") : current;
    }

    public static Champion renamed(Champion current, UUID player, String name) {
        if (current == null || !current.player().equals(player) || name(name).equals(current.name())) return current;
        return new Champion(current.damage(), current.player(), name(name), current.technique(), current.type());
    }

    public static String name(String name) {
        String clean = name == null ? null : CalloutMath.clean(name);
        return clean == null ? "" : clean;
    }

    public static String technique(String name) {
        if (name == null) return "";
        if (CalloutMath.isNameKey(name)) return name.length() <= MAX_KEY ? name : "";
        String clean = CalloutMath.clean(name);
        return clean == null ? "" : clean;
    }

    public static String type(String type) {
        if (type == null) return "";
        String lower = type.toLowerCase(Locale.ROOT);
        return TYPE.matcher(lower).matches() ? lower : "";
    }

    public static Shape shape(Champion c) {
        boolean technique = !c.technique().isEmpty(), type = !c.type().isEmpty();
        if (technique && type) return Shape.FULL;
        if (type) return Shape.TYPE_ONLY;
        return technique ? Shape.TECHNIQUE_ONLY : Shape.PLAIN;
    }
}

package com.dmzzero.punch;

import com.dmzzero.callout.CalloutMath;

import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

// the server's hardest Punch Machine hit: when a hit takes the title, who keeps it, and which parts of the line are known
public final class PunchChampionMath {
    /** A hit above this is a glitch, not a champion: it would hold the title for good. */
    public static final double MAX_DAMAGE = 1e15;
    public static final int MAX_NAME = 32;
    private static final int MAX_KEY = 128;
    private static final Pattern TYPE = Pattern.compile("[a-z][a-z_]{0,23}");

    private PunchChampionMath() {
    }

    /** The hit: technique is a DMZ lang key or typed words, "" when unknown; type is "wave", "strike", "ki", ..., "" when unknown. */
    public record Champion(double damage, UUID player, String name, String technique, String type) {
    }

    /** Which parts of "damage - player - technique (Type)" there is something to say for. */
    public enum Shape {
        FULL, TYPE_ONLY, TECHNIQUE_ONLY, PLAIN;

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static boolean valid(double damage) {
        return Double.isFinite(damage) && damage > 0 && damage <= MAX_DAMAGE;
    }

    /** Strictly harder than the champion's hit: a tie keeps the title where it is. */
    public static boolean beats(Champion current, double damage) {
        return valid(damage) && (current == null || damage > current.damage());
    }

    /** What a player's own record from before the champion existed does at login: the title if it beats the champion's hit. */
    public static Champion foldIn(Champion current, UUID player, String name, double best) {
        return beats(current, best) ? new Champion(best, player, name(name), "", "") : current;
    }

    /** The same champion under their current name. */
    public static Champion renamed(Champion current, UUID player, String name) {
        if (current == null || !current.player().equals(player) || name(name).equals(current.name())) return current;
        return new Champion(current.damage(), current.player(), name(name), current.technique(), current.type());
    }

    public static String name(String name) {
        String clean = name == null ? null : CalloutMath.clean(name);
        return clean == null ? "" : clean;
    }

    /** A technique's name as DMZ has it: a lang key whole, typed words cleaned and cut. "" when there's nothing to show. */
    public static String technique(String name) {
        if (name == null) return "";
        if (CalloutMath.isNameKey(name)) return name.length() <= MAX_KEY ? name : "";
        String clean = CalloutMath.clean(name);
        return clean == null ? "" : clean;
    }

    /** A technique type's lowercase name; anything that isn't one is dropped. */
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

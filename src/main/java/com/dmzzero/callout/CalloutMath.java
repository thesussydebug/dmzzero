package com.dmzzero.callout;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class CalloutMath {
    public static final int MAX_LENGTH = 32;
    public static final int MAX_JOINED = 2 * MAX_LENGTH + 1;
    private static final int MAX_CHANT = 48;
    private static final int TRAIL = 4;
    public static final int LIFE = 40;
    public static final int POP = 5;
    private static final int SHRINK = 8;
    public static final int REPEAT_TICKS = 60;
    public static final int REFRESHED_AGE = POP;
    private static final Pattern CODES = Pattern.compile("§.?");
    private static final Pattern SPACE = Pattern.compile("[\\s\\p{Cntrl}]+");
    private static final Pattern PLAIN_ID = Pattern.compile("[a-z0-9_.\\-]+");
    private static final Pattern NAME_KEY = Pattern.compile("technique(\\.[a-z0-9_\\-]+){2,}");
    private static final Pattern KAMEHAME_HA = Pattern.compile("(?i)\\b(kamehame)[ \\-]+(ha)\\b");

    private CalloutMath() {
    }

    public static String clean(String name) {
        return clean(name, MAX_LENGTH);
    }

    public static String clean(String name, int longest) {
        String s = plain(name);
        return s == null || s.length() <= longest ? s : s.substring(0, longest).trim();
    }

    private static String plain(String name) {
        if (name == null) return null;
        String s = SPACE.matcher(CODES.matcher(name).replaceAll("")).replaceAll(" ").trim();
        return s.isEmpty() ? null : s;
    }

    public static String shout(String name) {
        if (name.endsWith("!") || name.endsWith("?") || name.endsWith(".")) return name;
        return name + "!";
    }

    public static List<String> beats(String name, String stack) {
        List<String> out = new ArrayList<>();
        String clean = plain(name);
        if (clean == null) return out;
        String prefix = clean(stack);
        if (prefix != null) out.add(prefix);
        String[] words = KAMEHAME_HA.matcher(clean).replaceAll("$1$2").split("[ \\-]+");
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            if (w.isEmpty()) continue;
            String lower = w.toLowerCase(Locale.ROOT);
            if (lower.equals("kamehameha")) {
                for (int j = 0; j < 10; j += 2) out.add(w.substring(j, j + 2));
            } else {
                out.add(w);
                if (lower.equals("masenko") && i == words.length - 1) out.add("ha");
            }
        }
        return out;
    }

    public static int beatsShown(int heldTicks, int beatTicks, int beatCount) {
        if (beatCount < 2) return 0;
        if (beatTicks <= 0) return beatCount - 1;
        return Math.min(beatCount - 1, 1 + Math.max(0, heldTicks) / beatTicks);
    }

    public static String chant(List<String> beats, int shown) {
        int n = Math.min(shown, beats.size() - 1);
        if (n <= 0) return null;
        int from = 0, length = beats.subList(0, n).stream().mapToInt(b -> b.length() + TRAIL).sum() - 1;
        while (length > MAX_CHANT && from < n - 1) length -= beats.get(from++).length() + TRAIL;
        return String.join("... ", beats.subList(from, n)) + "...";
    }

    public static String finale(List<String> beats) {
        if (beats.size() < 2) return null;
        return shout(beats.get(beats.size() - 1).toUpperCase(Locale.ROOT));
    }

    public static String whole(List<String> beats, String name) {
        String clean = plain(name);
        if (clean == null) return null;
        String prefix = beats.size() > beats(clean, null).size() ? beats.get(0) + " " : "";
        return shout(prefix + clean);
    }

    public static boolean alive(int age) {
        return age >= 0 && age < LIFE;
    }

    public static float scale(int age) {
        if (!alive(age)) return 0f;
        if (age < POP) {
            float t = (age + 1) / (float) POP;
            return (float) (1 + 0.25 * Math.sin(Math.PI * t) - (1 - t) * (1 - t) * 0.9);
        }
        int left = LIFE - age;
        if (left < SHRINK) return left / (float) SHRINK * 0.9f;
        return 1f;
    }

    public static float rise(int age) {
        return 0.4f * Math.max(0, Math.min(age, LIFE)) / LIFE;
    }

    public static boolean repeat(String shown, String text, int ticksSince) {
        return shown != null && shown.equals(text) && ticksSince <= REPEAT_TICKS;
    }

    public static int textColor(int rgb) {
        return 0xFF000000 | mix(rgb, 0xFFFFFF, 0.55);
    }

    public static int outlineColor(int rgb) {
        return 0xFF000000 | mix(rgb, 0x000000, 0.65);
    }

    public static boolean isNameKey(String name) {
        return name != null && NAME_KEY.matcher(name).matches();
    }

    public static String wordsOf(String key) {
        StringBuilder out = new StringBuilder();
        for (String word : key.substring(key.lastIndexOf('.') + 1).split("[_\\-]+")) {
            if (word.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    public static List<String> langKeys(String techniqueId) {
        if (techniqueId == null || !PLAIN_ID.matcher(techniqueId).matches() || techniqueId.contains("..")) return List.of();
        return List.of("technique.dragonminez." + techniqueId, "technique.dmzsparking." + techniqueId, "technique.dmzrevamp." + techniqueId);
    }

    private static int mix(int rgb, int toward, double share) {
        int r = (int) Math.round((rgb >> 16 & 0xFF) * (1 - share) + (toward >> 16 & 0xFF) * share);
        int g = (int) Math.round((rgb >> 8 & 0xFF) * (1 - share) + (toward >> 8 & 0xFF) * share);
        int b = (int) Math.round((rgb & 0xFF) * (1 - share) + (toward & 0xFF) * share);
        return r << 16 | g << 8 | b;
    }
}

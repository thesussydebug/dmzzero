package com.dmzzero.cooldown;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CooldownList {
    public static final String TECHNIQUE = "TechniqueCooldown_";
    private static final int TICKS = 20;
    private static final Set<String> INTERNAL = Set.of("CombatTimer", "BabaAggroGrace", "DrainActive", "DashActive", "MajinReviveActive",
            "KnockdownInvulnerability", "StaminaPause", "CombatFlyLock", "CombatFlyImpulseCd", "AdrenalineActive", "NamekRegenActive", "ZenkaiTempBuff");

    public record Entry(String key, int seconds) {
        public boolean technique() {
            return key.startsWith(TECHNIQUE);
        }

        public String id() {
            return technique() ? key.substring(TECHNIQUE.length()) : key;
        }
    }

    private CooldownList() {
    }

    public static List<Entry> of(Map<String, Integer> ticks) {
        List<Entry> out = new ArrayList<>();
        ticks.forEach((key, left) -> {
            if (key != null && left != null && left > 0 && !INTERNAL.contains(key)) out.add(new Entry(key, seconds(left)));
        });
        out.sort(Comparator.comparingInt(Entry::seconds).reversed().thenComparing(Entry::key));
        return out;
    }

    static int seconds(int ticks) {
        return (ticks + TICKS - 1) / TICKS;
    }

    public static String text(int seconds) {
        int h = seconds / 3600, m = seconds / 60 % 60, s = seconds % 60;
        if (h > 0) return h + "h " + m + "m";
        return m > 0 ? m + "m " + s + "s" : s + "s";
    }

    static String words(String key) {
        String plain = key.replaceAll("(?i)(cooldown|cd|_)", " ").replaceAll("([a-z])([A-Z])", "$1 $2").trim().replaceAll(" +", " ");
        return plain.isEmpty() ? key : plain;
    }
}

package com.dmzzero.potential;

import com.dmzzero.ZeroConfig;
import net.minecraftforge.common.ForgeConfigSpec;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Potential {
    public static final int MIN = 1;
    public static final int MAX = 5;

    public static final double TP_PER_LEVEL = 0.50;
    public static final double MASTERY_PER_LEVEL = 0.50;
    private static final double[] DEFAULT_CHANCES = {59, 25, 10, 5, 1};
    public static final double SAME_AS_GENERAL = -1;
    public static final List<String> RACES = List.of("human", "saiyan", "namekian", "frostdemon", "bioandroid", "majin", "glind");
    public static final List<String> CLASSES = List.of("warrior", "spiritualist", "martialartist", "berserker", "paladin", "tank", "cleric", "unversed");

    private Potential() {
    }

    public static double defaultChance(int potential) {
        return DEFAULT_CHANCES[potential - MIN];
    }

    public static int roll(double r) {
        return roll(r, DEFAULT_CHANCES);
    }

    public static int roll(double r, double[] chances) {
        double[] c = usable(chances) ? chances : DEFAULT_CHANCES;
        double total = total(c), reached = 0;
        for (int potential = MAX; potential > MIN; potential--) {
            reached += c[potential - MIN];
            if (r < reached / total) return potential;
        }
        return MIN;
    }

    public static double[] percents(double[] chances) {
        double[] c = usable(chances) ? chances : DEFAULT_CHANCES;
        double total = total(c);
        double[] out = new double[c.length];
        for (int i = 0; i < c.length; i++) out[i] = c[i] * 100 / total;
        return out;
    }

    public static String percentText(double percent) {
        return String.format(Locale.ROOT, percent == 0 || percent >= 1 ? "%.0f%%" : "%.1f%%", percent);
    }

    public static double[] chances() {
        double[] out = new double[MAX - MIN + 1];
        for (int p = MIN; p <= MAX; p++) out[p - MIN] = ZeroConfig.read(ZeroConfig.SERVER.potentialChances.get(p - MIN), defaultChance(p));
        return out;
    }

    public static double[] chancesFor(String race, String characterClass) {
        double[] byClass = overriding(chances(), own(ZeroConfig.SERVER.potentialClassChances, characterClass));
        return overriding(byClass, own(ZeroConfig.SERVER.potentialRaceChances, race));
    }

    private static double[] own(Map<String, List<ForgeConfigSpec.DoubleValue>> table, String name) {
        double[] out = new double[MAX - MIN + 1];
        Arrays.fill(out, SAME_AS_GENERAL);
        List<ForgeConfigSpec.DoubleValue> values = name == null ? null : table.get(name.toLowerCase(Locale.ROOT));
        if (values != null) for (int p = MIN; p <= MAX; p++) out[p - MIN] = ZeroConfig.read(values.get(p - MIN), SAME_AS_GENERAL);
        return out;
    }

    public static double[] overriding(double[] base, double[] own) {
        double[] out = base.clone();
        for (int i = 0; i < out.length && i < own.length; i++) if (own[i] >= 0) out[i] = own[i];
        return out;
    }

    private static boolean usable(double[] chances) {
        if (chances == null || chances.length != MAX - MIN + 1) return false;
        for (double c : chances) if (!Double.isFinite(c) || c < 0) return false;
        return total(chances) > 0;
    }

    private static double total(double[] chances) {
        double total = 0;
        for (double c : chances) total += c;
        return total;
    }

    public static boolean isValid(int potential) {
        return potential >= MIN && potential <= MAX;
    }

    public static int wished(int potential, int upTo) {
        return isValid(potential) && potential < Math.min(upTo, MAX) ? potential + 1 : potential;
    }

    public static double tpMultiplier(int potential) {
        return tpMultiplier(potential, ZeroConfig.read(ZeroConfig.SERVER.potentialTp, TP_PER_LEVEL));
    }

    public static double masteryMultiplier(int potential) {
        return masteryMultiplier(potential, ZeroConfig.read(ZeroConfig.SERVER.potentialMastery, MASTERY_PER_LEVEL));
    }

    public static double tpMultiplier(int potential, double perLevel) {
        return isValid(potential) && Double.isFinite(perLevel) ? 1.0 + perLevel * (potential - 1) : 1.0;
    }

    public static double masteryMultiplier(int potential, double perLevel) {
        return isValid(potential) && Double.isFinite(perLevel) ? 1.0 + perLevel * (potential - 1) : 1.0;
    }

    public static double zenkaiMultiplier(int potential, double perLevel) {
        return isValid(potential) ? 1.0 + perLevel * (potential - 1) : 1.0;
    }

    public static boolean zenkaiRaises(double r, double percent) {
        return r * 100 < percent;
    }

    public static TpScale scaleTp(int gain, double multiplier, double carry) {
        double exact = gain * multiplier + carry;
        if (exact >= Integer.MAX_VALUE) return new TpScale(Integer.MAX_VALUE, 0.0);
        int whole = (int) Math.floor(exact);
        return new TpScale(whole, exact - whole);
    }

    public record TpScale(int gain, double carry) {
    }
}

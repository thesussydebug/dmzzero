package com.dmzzero.impact;

public final class ImpactMath {
    public static final int MAX_CRACKS = 24;
    public static final int AURA_RAMP_TICKS = 120;
    public static final int FULL_CRACK_STAGE = 9;
    public static final int MAX_TIER = 5;
    public static final int NPC_CLASH_TIER = 3;
    private static final int CRACK_ID_OFFSET = 1_000_000;
    private static final int CRACK_ENTITY_ID_SPAN = 80_000_000;
    private static final float CHARGE_STEP_LEAD = 0.1f;
    private static final float CHARGE_STEP_EASE = 0.08f;
    private static final float MAX_CHARGE_LEAD = 0.25f;
    private static final float QUAKE_DEGREES_PER_TIER = 0.3f;
    private static final double DMZ_DEFAULT_MAX_MASTERY = 100.0;
    private static final int STORM_FROM_TIER = 4;
    private static final float CLOUDS_GATHER = 0.08f;
    private static final float CLOUDS_CLEAR = 0.03f;

    private ImpactMath() {
    }

    public static float flicker(float oldToNewLook, double time) {
        if (oldToNewLook <= 0.1f) return Math.max(0f, oldToNewLook);
        if (oldToNewLook >= 0.98f) return 1f;
        double period = 10.0 - 7.0 * oldToNewLook;
        double cycles = time / period;
        long cycle = (long) Math.floor(cycles);
        boolean skipped = unit(cycle) > 0.35 + oldToNewLook;
        if (!skipped && cycles - cycle < 0.25 + 0.45 * oldToNewLook) return 1f;
        return oldToNewLook * oldToNewLook * 0.6f;
    }

    private static double unit(long n) {
        long z = n * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        z = z ^ (z >>> 31);
        return (z >>> 11) * 0x1.0p-53;
    }

    public static int crackId(int entityId, int slot) {
        return fakeBreakerId(CRACK_ID_OFFSET + (Math.floorMod(entityId, CRACK_ENTITY_ID_SPAN)) * MAX_CRACKS + slot);
    }

    static int fakeBreakerId(int positive) {
        return -positive;
    }

    public static int maxCracks(int tier) {
        return 4 + 3 * tier;
    }

    public static int crackStageCap(float progress) {
        return Math.min(FULL_CRACK_STAGE, (int) (Math.max(0f, progress) * 10f));
    }

    public static float easeCharge(float progress, float raw) {
        float eased = progress + (Math.min(1f, raw + CHARGE_STEP_LEAD) - progress) * CHARGE_STEP_EASE;
        return eased < raw || eased > raw + MAX_CHARGE_LEAD ? raw : eased;
    }

    public static double crackRadius(int tier) {
        return 2.0 + tier;
    }

    public static double shockwaveRadius(int tier) {
        return 3.0 + 1.5 * tier;
    }

    public static double breakRadius(int tier) {
        return 1.5 + tier;
    }

    public static double lightningChance(int tier, float progress) {
        return (0.006 + 0.004 * tier) * (0.5 + progress);
    }

    public static float auraIntensity(int chargeTicks) {
        return Math.min(1f, Math.max(0, chargeTicks) / (float) AURA_RAMP_TICKS);
    }

    public static float falloff(double distance, double range) {
        if (distance >= range) return 0f;
        float f = (float) (1.0 - Math.max(0.0, distance) / range);
        return f * f;
    }

    public static float quakeAmplitude(int tier) {
        return QUAKE_DEGREES_PER_TIER * Math.max(0, tier - 1);
    }

    public static double masteryRatio(double mastery, Double max) {
        double cap = max == null ? DMZ_DEFAULT_MAX_MASTERY : max;
        if (cap <= 0) return 0;
        return Math.max(0, Math.min(1, mastery / cap));
    }

    public static float stormTarget(int tier, float factor, float strength) {
        if (tier < STORM_FROM_TIER) return 0f;
        float f = Math.max(0f, Math.min(1f, factor));
        return Math.min(1f, (tier >= 5 ? 1f : 0.7f) * f * Math.max(0f, strength));
    }

    public static int scaled(int count, double strength) {
        return Math.max(1, (int) Math.round(count * strength));
    }

    public static float thunder(float storm, int tier) {
        return tier >= 5 ? storm : storm * 0.5f;
    }

    public static float easeStorm(float storm, float target) {
        float next = storm + (target - storm) * (target > storm ? CLOUDS_GATHER : CLOUDS_CLEAR);
        return Math.abs(next - target) < 0.001f ? target : next;
    }

    public static int clashTier(int... tiers) {
        int tier = tiers.length == 0 ? NPC_CLASH_TIER : 1;
        for (int t : tiers) tier = Math.max(tier, t);
        return Math.max(1, Math.min(MAX_TIER, tier));
    }

    public static double clashRadius(int tier, int age) {
        return Math.min(2.0 + tier, 1.0 + age / 30.0);
    }
}

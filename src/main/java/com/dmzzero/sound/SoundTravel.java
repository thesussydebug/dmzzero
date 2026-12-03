package com.dmzzero.sound;

public final class SoundTravel {
    public static final double NEAR = 32;
    public static final int MAX_DELAY_TICKS = 100;
    public static final float SOURCE_VOLUME = 3;
    public static final double FAR_COPY_DISTANCE = 4;
    private static final double BLOCKS_PER_VOLUME = 16;
    public static final double SOURCE_REACH = SOURCE_VOLUME * BLOCKS_PER_VOLUME;
    private static final double FAR_GAIN = 0.5;
    private static final double FAR_COPY_FADE = 1 - FAR_COPY_DISTANCE / BLOCKS_PER_VOLUME;
    private static final double BURST_RANGE_PER_TIER = 48;
    private static final int LOUD_TIER = 3;

    private SoundTravel() {
    }

    public static int ticks(double distance, double blocksPerSecond) {
        if (!Double.isFinite(distance) || distance <= NEAR || !(blocksPerSecond > 0)) return 0;
        return (int) Math.min(MAX_DELAY_TICKS, Math.round(distance / blocksPerSecond * 20));
    }

    public static boolean heardAtSource(double distance, double range) {
        return distance < handover(range);
    }

    public static double handover(double range) {
        double far = FAR_GAIN * FAR_COPY_FADE, slope = 1 / SOURCE_REACH - far / range;
        return slope > 0 ? Math.min(SOURCE_REACH, (1 - far) / slope) : SOURCE_REACH;
    }

    public static float gain(double distance, double range) {
        if (!Double.isFinite(distance) || !(range > 0) || distance >= range) return 0;
        return (float) (FAR_GAIN * (1 - Math.max(0, distance) / range));
    }

    public static double burstRange(int tier, double max) {
        return tier < LOUD_TIER ? 0 : Math.min(max, BURST_RANGE_PER_TIER * tier);
    }
}

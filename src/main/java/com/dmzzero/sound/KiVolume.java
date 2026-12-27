package com.dmzzero.sound;

import java.util.Set;

public final class KiVolume {
    private static final Set<String> UNPREFIXED = Set.of("kiblast_shoot", "laserbeam");
    private static final int HALVINGS = 20;

    private KiVolume() {
    }

    public static boolean isKi(String sound) {
        return sound.startsWith("ki_") || UNPREFIXED.contains(sound);
    }

    public static boolean isImpact(String sound) {
        return sound.equals("ki_explosion_impact");
    }

    public static float quieter(float volume, double share, double slider, double distance) {
        if (volume <= 1 || share <= 0) return (float) (volume * share);
        double wanted = share * heard(volume, slider, distance);
        double low = 0, high = volume;
        for (int i = 0; i < HALVINGS; i++) {
            double middle = (low + high) / 2;
            if (heard(middle, slider, distance) < wanted) low = middle;
            else high = middle;
        }
        return (float) high;
    }

    private static double heard(double volume, double slider, double distance) {
        double reach = SoundTravel.BLOCKS_PER_VOLUME * Math.max(1, volume);
        return Math.min(1, volume * slider) * Math.max(0, 1 - distance / reach);
    }
}

package com.dmzzero.blast;

import net.minecraft.SharedConstants;
import net.minecraft.world.phys.Vec3;

public final class ChargeMath {
    private static final double STEEP = 0.99;
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 EAST = new Vec3(1, 0, 0);

    private ChargeMath() {
    }

    public static float share(long heldTicks, int maxTicks) {
        if (maxTicks <= 0 || heldTicks <= 0) return 0f;
        return (float) Math.min(1.0, heldTicks / (double) maxTicks);
    }

    public static float grown(float base, float share, double atFull) {
        return (float) (base * (1 + (atFull - 1) * Math.max(0, Math.min(1, share))));
    }

    public static float kiPerTick(float maxKi, double shareOfMaxPerSecond) {
        return (float) (Math.max(0, maxKi) * Math.max(0, shareOfMaxPerSecond) / SharedConstants.TICKS_PER_SECOND);
    }

    public static Vec3 turned(Vec3 aim, double degrees, double roll) {
        Vec3 ahead = aim.normalize();
        Vec3 right = ahead.cross(Math.abs(ahead.y) > STEEP ? EAST : UP).normalize();
        Vec3 above = right.cross(ahead);
        double off = Math.toRadians(degrees), around = Math.toRadians(roll);
        Vec3 aside = right.scale(Math.cos(around)).add(above.scale(Math.sin(around)));
        return ahead.scale(Math.cos(off)).add(aside.scale(Math.sin(off))).scale(aim.length());
    }

    public static double between(double one, double other, double share) {
        double least = Math.min(one, other), most = Math.max(one, other);
        return least + (most - least) * Math.max(0, Math.min(1, share));
    }
}

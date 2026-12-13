package com.dmzzero.moon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;

public final class MoonState {
    private static final long SPOT_NANOS = 5_000_000_000L;
    private static volatile boolean clientGone;
    private static volatile MoonSpot clientSpot;
    private static volatile long clientSpotAt;

    private MoonState() {
    }

    public static boolean gone(Level level) {
        if (level == null) return false;
        if (level.isClientSide()) return clientGone;
        return level instanceof ServerLevel server && hasMoon(server) && MoonSave.get(server).gone();
    }

    public static boolean hasMoon(Level level) {
        DimensionType type = level.dimensionType();
        return type.hasSkyLight() && !type.hasFixedTime() && BuiltinDimensionTypes.OVERWORLD_EFFECTS.equals(type.effectsLocation());
    }

    public static void setClient(boolean gone) {
        clientGone = gone;
    }

    public static boolean clientGone() {
        return clientGone;
    }

    public static void setClientSpot(MoonSpot spot) {
        clientSpot = spot;
        clientSpotAt = System.nanoTime();
    }

    public static MoonSpot clientSpot() {
        MoonSpot spot = clientSpot;
        return spot != null && System.nanoTime() - clientSpotAt <= SPOT_NANOS ? spot : null;
    }
}

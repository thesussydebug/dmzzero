package com.dmzzero.moon;

import net.minecraft.SharedConstants;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class FakeMoonMath {
    static final long MINUTE = 60L * SharedConstants.TICKS_PER_SECOND;
    private static final int CHUNK = 16;
    private static final int MAX_CHUNKS = 64;

    private FakeMoonMath() {
    }

    public static double needed(double summonerPower, int percent) {
        if (!Double.isFinite(summonerPower) || summonerPower <= 0 || percent <= 0) return 0;
        return summonerPower * percent / 100.0;
    }

    public static boolean breaks(double attackerPower, double summonerPower, int percent) {
        return Double.isFinite(attackerPower) && attackerPower >= needed(summonerPower, percent);
    }

    public static boolean stays(SummonerGone rule, long now, long summonedAt, int minutes) {
        return switch (rule) {
            case STAYS -> true;
            case TIMER -> now - summonedAt < minutes * MINUTE;
            case GOES -> false;
        };
    }

    public static List<int[]> chunksOnLine(double x0, double z0, double x1, double z1) {
        List<int[]> out = new ArrayList<>();
        if (!Double.isFinite(x0) || !Double.isFinite(z0) || !Double.isFinite(x1) || !Double.isFinite(z1)) return out;
        int cx = Math.floorDiv((int) Math.floor(x0), CHUNK), cz = Math.floorDiv((int) Math.floor(z0), CHUNK);
        int ex = Math.floorDiv((int) Math.floor(x1), CHUNK), ez = Math.floorDiv((int) Math.floor(z1), CHUNK);
        double dx = x1 - x0, dz = z1 - z0;
        int sx = dx > 0 ? 1 : -1, sz = dz > 0 ? 1 : -1;
        double nextX = dx == 0 ? Double.POSITIVE_INFINITY : ((sx > 0 ? cx + 1 : cx) * CHUNK - x0) / dx;
        double nextZ = dz == 0 ? Double.POSITIVE_INFINITY : ((sz > 0 ? cz + 1 : cz) * CHUNK - z0) / dz;
        double stepX = dx == 0 ? Double.POSITIVE_INFINITY : CHUNK / Math.abs(dx);
        double stepZ = dz == 0 ? Double.POSITIVE_INFINITY : CHUNK / Math.abs(dz);
        out.add(new int[]{cx, cz});
        while (cx != ex || cz != ez) {
            if (out.size() >= MAX_CHUNKS) return new ArrayList<>();
            if (nextX < nextZ) {
                cx += sx;
                nextX += stepX;
            } else {
                cz += sz;
                nextZ += stepZ;
            }
            out.add(new int[]{cx, cz});
        }
        return out;
    }

    static final class Recent {
        private final int limit;
        private final Set<UUID> ids = new LinkedHashSet<>();

        Recent(int limit) {
            this.limit = limit;
        }

        void add(UUID id) {
            if (ids.add(id) && ids.size() > limit) ids.remove(ids.iterator().next());
        }

        boolean contains(UUID id) {
            return ids.contains(id);
        }

        void clear() {
            ids.clear();
        }
    }
}

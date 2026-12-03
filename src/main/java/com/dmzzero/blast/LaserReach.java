package com.dmzzero.blast;

public final class LaserReach {
    private static final int CHUNK = 16;
    private static final double MARGIN = 1.0;
    private static final double TIE = 1.0E-6;

    @FunctionalInterface
    public interface Chunks {
        boolean loaded(int chunkX, int chunkZ);
    }

    private LaserReach() {
    }

    public static double inLoadedChunks(double x, double z, double dirX, double dirZ, double max, Chunks chunks) {
        double unloaded = toUnloaded(x, z, dirX, dirZ, max + MARGIN, chunks);
        return Math.min(max, Math.max(0, unloaded - MARGIN));
    }

    private static double toUnloaded(double x, double z, double dirX, double dirZ, double limit, Chunks chunks) {
        int cx = cell(x), cz = cell(z);
        if (!chunks.loaded(cx, cz)) return 0;
        int stepX = (int) Math.signum(dirX), stepZ = (int) Math.signum(dirZ);
        double nextX = firstBorder(x, cx, dirX), nextZ = firstBorder(z, cz, dirZ);
        double spanX = CHUNK / Math.abs(dirX), spanZ = CHUNK / Math.abs(dirZ);
        while (true) {
            double t = Math.min(nextX, nextZ);
            if (t > limit) return Double.POSITIVE_INFINITY;
            boolean crossX = nextX <= t + TIE, crossZ = nextZ <= t + TIE;
            if (crossX && crossZ && !(chunks.loaded(cx + stepX, cz) && chunks.loaded(cx, cz + stepZ))) return t;
            if (crossX) {
                cx += stepX;
                nextX += spanX;
            }
            if (crossZ) {
                cz += stepZ;
                nextZ += spanZ;
            }
            if (!chunks.loaded(cx, cz)) return t;
        }
    }

    private static int cell(double pos) {
        return (int) Math.floor(pos / CHUNK);
    }

    private static double firstBorder(double pos, int cell, double dir) {
        if (dir > 0) return ((cell + 1) * CHUNK - pos) / dir;
        if (dir < 0) return (cell * CHUNK - pos) / dir;
        return Double.POSITIVE_INFINITY;
    }
}

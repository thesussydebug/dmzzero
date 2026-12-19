package com.dmzzero;

import net.minecraft.server.level.ServerPlayer;

public final class News {
    private News() {
    }

    public static boolean hears(ServerPlayer p, double x, double y, double z) {
        double range = ZeroConfig.SERVER.newsRange.get();
        return range > 0 && p.distanceToSqr(x, y, z) <= range * range;
    }
}

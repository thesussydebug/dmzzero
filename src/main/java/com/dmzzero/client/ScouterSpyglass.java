package com.dmzzero.client;

import com.dmzzero.ZeroConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

public final class ScouterSpyglass {
    private ScouterSpyglass() {
    }

    public static double range(double normal) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !player.isScoping() || !ZeroConfig.read(ZeroConfig.SERVER.scouterSpyglass, false)) return normal;
        return Math.max(normal, ZeroConfig.read(ZeroConfig.SERVER.scouterSpyglassRange, 0));
    }
}

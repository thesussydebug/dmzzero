package com.dmzzero.client;

import com.dmzzero.ZeroConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

public final class OtherAuras {
    private OtherAuras() {
    }

    public static boolean hidden(Player player) {
        return ZeroConfig.CLIENT.hideOtherAuras.get() && player != Minecraft.getInstance().player;
    }
}

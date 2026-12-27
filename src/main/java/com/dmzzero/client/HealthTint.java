package com.dmzzero.client;

import com.dmzzero.ZeroConfig;
import com.dmzzero.blast.BlastColor;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

public final class HealthTint {
    private HealthTint() {
    }

    public static int of(int rgb) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !ZeroConfig.CLIENT.effectHealth.get()) return rgb;
        if (player.hasEffect(MobEffects.POISON)) return BlastColor.or(ZeroConfig.CLIENT.poisonHealth.get(), rgb);
        if (player.hasEffect(MobEffects.WITHER)) return BlastColor.or(ZeroConfig.CLIENT.witherHealth.get(), rgb);
        return rgb;
    }
}

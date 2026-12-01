package com.dmzzero.flight;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class UnderwaterMining {
    private static Boolean testOn;

    private UnderwaterMining() {
    }

    public static void setTestOn(Boolean on) {
        testOn = on;
    }

    private static boolean on() {
        return testOn != null ? testOn : ZeroConfig.read(ZeroConfig.SERVER.underwaterMining, false);
    }

    static boolean applies(Player player) {
        return player.isEyeInFluid(FluidTags.WATER) && !player.isPassenger() && on();
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (!applies(player)) return;
        boolean slowedByWater = !EnchantmentHelper.hasAquaAffinity(player);
        double share = ZeroConfig.read(ZeroConfig.SERVER.underwaterMiningSpeed, MiningMath.VANILLA_SHARE);
        event.setNewSpeed(MiningMath.underwater(event.getNewSpeed(), slowedByWater, !player.onGround(), share));
    }
}

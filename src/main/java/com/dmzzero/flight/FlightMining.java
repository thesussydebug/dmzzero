package com.dmzzero.flight;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class FlightMining {
    private static Boolean testOn;

    private FlightMining() {
    }

    public static void setTestOn(Boolean on) {
        testOn = on;
    }

    private static boolean on() {
        return testOn != null ? testOn : ZeroConfig.read(ZeroConfig.SERVER.fullSpeedMining, false);
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (player.onGround() || player.isPassenger() || !on() || !FlightImpacts.flySkill(player) || UnderwaterMining.applies(player)) return;
        double share = ZeroConfig.read(ZeroConfig.SERVER.miningSpeed, MiningMath.VANILLA_SHARE);
        event.setNewSpeed(MiningMath.inFlight(event.getNewSpeed(), share));
    }
}

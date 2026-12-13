package com.dmzzero.potential;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.compat.DmzUltra;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class PotentialChoice {
    private static final String ULTRA_GROWTH_MODIFIER = "dmzultra:potential";
    private static volatile boolean decided;
    private static volatile boolean usesUltras;
    private static volatile boolean ultraStillOn;

    private PotentialChoice() {
    }

    public static boolean usesUltras() {
        return usesUltras;
    }

    public static boolean ultraStillOn() {
        return ultraStillOn;
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        if (decided) return;
        decided = true;
        boolean ultraHasPotential = DmzUltra.hasPotential();
        usesUltras = usesUltras(ultraHasPotential, ZeroConfig.SERVER.useUltraPotential.get());
        if (usesUltras) {
            DMZZero.LOG.info("Using DMZ Ultra's Potential; DMZ Zero's Potential is off until a restart");
        } else if (ultraHasPotential) {
            if (DmzUltra.removeGrowthModifier(ULTRA_GROWTH_MODIFIER)) {
                DMZZero.LOG.info("Using DMZ Zero's Potential; removed DMZ Ultra's growth modifier {}", ULTRA_GROWTH_MODIFIER);
            } else {
                ultraStillOn = true;
                DMZZero.LOG.warn("Couldn't remove DMZ Ultra's growth modifier {}; if Ultra has it, both mods' Potential raise TP and mastery", ULTRA_GROWTH_MODIFIER);
            }
        }
    }

    static boolean usesUltras(boolean ultraHasPotential, boolean setting) {
        return ultraHasPotential && setting;
    }
}

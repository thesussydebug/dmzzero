package com.dmzzero.compat;

import net.minecraftforge.fml.ModList;

public final class BattlePowerTp {
    private static final String MOD_ID = "dmzbptpscaling";

    private BattlePowerTp() {
    }

    public static boolean installed() {
        ModList mods = ModList.get();
        return mods != null && mods.isLoaded(MOD_ID);
    }
}

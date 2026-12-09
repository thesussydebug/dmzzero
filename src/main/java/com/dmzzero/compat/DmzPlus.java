package com.dmzzero.compat;

import net.minecraftforge.fml.ModList;

public final class DmzPlus {
    private static final String MOD_ID = "dmzplus";

    private DmzPlus() {
    }

    public static boolean installed() {
        return ModList.get().isLoaded(MOD_ID);
    }
}

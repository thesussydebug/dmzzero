package com.dmzzero.client;

import com.dmzzero.DMZZero;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;

final class FaulconerScore {
    private static final String MOD_ID = "dmzfaulconerscore";
    private static final String CONFIG = "com.lcd.dmzfaulconerscore.config.ClientMusicConfig";
    private static ForgeConfigSpec.BooleanValue music;
    private static boolean loaded;
    private static boolean looked;

    private FaulconerScore() {
    }

    static boolean musicOn() {
        if (!looked) look();
        if (!loaded) return false;
        try {
            return music == null || music.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    private static void look() {
        looked = true;
        loaded = ModList.get().isLoaded(MOD_ID);
        if (!loaded) return;
        try {
            music = (ForgeConfigSpec.BooleanValue) Class.forName(CONFIG).getField("ENABLED").get(null);
        } catch (ReflectiveOperationException | ClassCastException e) {
            DMZZero.LOG.warn("Faulconer Score's music setting not found; fight music stays off while it's installed", e);
        }
    }
}

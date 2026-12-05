package com.dmzzero.settings;

import com.dmzzero.DMZZero;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;

import java.util.Set;

public final class ConfigHeader {
    public static final String CREATED_BY = "createdBy";
    public static final String VERSION = "configVersion";
    static final Set<String> KEYS = Set.of(CREATED_BY, VERSION);

    private ConfigHeader() {
    }

    public static void define(ForgeConfigSpec.Builder b) {
        b.comment("The DMZ Zero version that created this file.")
                .define(CREATED_BY, ConfigHeader::thisVersion, String.class::isInstance);
        b.comment("This file's config version. A newer DMZ Zero reads it to carry your settings over, so leave it as it is.")
                .define(VERSION, () -> ConfigMigration.CURRENT, v -> v instanceof Integer i && i >= 0);
    }

    static String thisVersion() {
        ModList mods = ModList.get();
        return "DMZ Zero " + (mods == null ? "(unknown version)" : DMZZero.version(mods, DMZZero.MOD_ID));
    }
}

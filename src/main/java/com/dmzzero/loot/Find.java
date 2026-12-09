package com.dmzzero.loot;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraftforge.common.ForgeConfigSpec;

public enum Find implements StringRepresentable {
    PIGLIN_BARTERING("gameplay/piglin_bartering", false, ZeroConfig.SERVER.piglinGoods, ZeroConfig.SERVER.piglinGoodsChance),
    SNIFFER_DIGGING("gameplay/sniffer_digging", false, ZeroConfig.SERVER.snifferFinds, ZeroConfig.SERVER.snifferFindsChance),
    SIMPLE_DUNGEON("chests/simple_dungeon", true, ZeroConfig.SERVER.chestFinds, ZeroConfig.SERVER.dungeonChests),
    ABANDONED_MINESHAFT("chests/abandoned_mineshaft", true, ZeroConfig.SERVER.chestFinds, ZeroConfig.SERVER.mineshaftChests),
    SHIPWRECK_TREASURE("chests/shipwreck_treasure", true, ZeroConfig.SERVER.chestFinds, ZeroConfig.SERVER.shipwreckChests),
    BURIED_TREASURE("chests/buried_treasure", true, ZeroConfig.SERVER.chestFinds, ZeroConfig.SERVER.buriedTreasureChests);

    private final String path;
    private final boolean adds;
    private final ForgeConfigSpec.BooleanValue on;
    private final ForgeConfigSpec.DoubleValue chance;

    Find(String path, boolean adds, ForgeConfigSpec.BooleanValue on, ForgeConfigSpec.DoubleValue chance) {
        this.path = path;
        this.adds = adds;
        this.on = on;
        this.chance = chance;
    }

    public ResourceLocation table() {
        return new ResourceLocation(DMZZero.MOD_ID, path);
    }

    public ResourceLocation vanillaTable() {
        return new ResourceLocation(path);
    }

    public boolean adds() {
        return adds;
    }

    public double chance() {
        return chance.get();
    }

    public boolean happens(double roll) {
        return on.get() && roll < chance();
    }

    @Override
    public String getSerializedName() {
        return path.substring(path.indexOf('/') + 1);
    }
}

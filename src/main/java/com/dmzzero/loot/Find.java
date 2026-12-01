package com.dmzzero.loot;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraftforge.common.ForgeConfigSpec;

public enum Find implements StringRepresentable {
    PIGLIN_BARTERING("piglin_bartering", ZeroConfig.SERVER.piglinGoods, ZeroConfig.SERVER.piglinGoodsChance),
    SNIFFER_DIGGING("sniffer_digging", ZeroConfig.SERVER.snifferFinds, ZeroConfig.SERVER.snifferFindsChance);

    private final String name;
    private final ForgeConfigSpec.BooleanValue on;
    private final ForgeConfigSpec.DoubleValue chance;

    Find(String name, ForgeConfigSpec.BooleanValue on, ForgeConfigSpec.DoubleValue chance) {
        this.name = name;
        this.on = on;
        this.chance = chance;
    }

    public ResourceLocation table() {
        return new ResourceLocation(DMZZero.MOD_ID, "gameplay/" + name);
    }

    public boolean happens(double roll) {
        return on.get() && roll < chance.get();
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}

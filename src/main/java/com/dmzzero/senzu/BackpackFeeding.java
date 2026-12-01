package com.dmzzero.senzu;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class BackpackFeeding {
    private static final TagKey<Item> KEPT = TagKey.create(Registries.ITEM, new ResourceLocation(DMZZero.MOD_ID, "kept_in_backpacks"));

    private BackpackFeeding() {
    }

    public static boolean keeps(ItemStack food) {
        return food.is(KEPT) && ZeroConfig.read(ZeroConfig.SERVER.senzuKeptInBackpacks, false);
    }
}

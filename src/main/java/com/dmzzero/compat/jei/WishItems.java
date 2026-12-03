package com.dmzzero.compat.jei;

import com.dmzzero.DMZZero;
import com.dragonminez.common.util.gson.GsonUtils;
import com.dragonminez.common.util.types.items.GenericItemDTO;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.wishes.ItemListWish;
import com.dragonminez.common.wish.wishes.ItemWish;
import com.dragonminez.common.wish.wishes.MultiItemWish;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.stream.Stream;

final class WishItems {
    private WishItems() {
    }

    static List<ItemStack> of(Wish wish) {
        try {
            return stacks(wish).filter(stack -> !stack.isEmpty()).toList();
        } catch (JsonParseException e) {
            DMZZero.LOG.warn("Couldn't read the items of the wish {}", wish.getName(), e);
            return List.of();
        }
    }

    private static Stream<ItemStack> stacks(Wish wish) {
        if (wish instanceof ItemWish) return WishJson.single(json(wish)).stream().map(WishItems::stack);
        if (wish instanceof MultiItemWish) return WishJson.pairs(json(wish)).stream().map(WishItems::stack);
        if (!(wish instanceof ItemListWish)) return Stream.empty();
        return WishJson.list(json(wish)).stream().map(item -> GsonUtils.NETWORK.fromJson(item, GenericItemDTO.class).getItemStack());
    }

    private static JsonObject json(Wish wish) {
        return GsonUtils.NETWORK.toJsonTree(wish, Wish.class).getAsJsonObject();
    }

    private static ItemStack stack(WishJson.Item wished) {
        ResourceLocation id = ResourceLocation.tryParse(wished.id());
        Item item = id == null ? null : ForgeRegistries.ITEMS.getValue(id);
        return item == null ? ItemStack.EMPTY : new ItemStack(item, wished.count());
    }
}

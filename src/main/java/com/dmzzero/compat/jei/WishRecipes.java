package com.dmzzero.compat.jei;

import com.dmzzero.ZeroConfig;
import com.dragonminez.common.dragonball.DragonBallDefinitions;
import com.dragonminez.common.dragonball.DragonDefinition;
import com.dragonminez.common.init.MainItems;
import com.dragonminez.common.wish.DragonWishRegistry;
import com.dragonminez.common.wish.Wish;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

final class WishRecipes {
    private WishRecipes() {
    }

    static Object source() {
        return List.of(wishes(), List.copyOf(DragonBallDefinitions.getDragons()));
    }

    static List<WishRecipe> all() {
        List<WishRecipe> recipes = new ArrayList<>();
        new TreeMap<>(wishes()).forEach((list, wishes) -> {
            List<DragonDefinition> dragons = DragonBallDefinitions.getDragons().stream().filter(dragon -> list.equals(dragon.getWishScreenId())).toList();
            for (DragonDefinition dragon : dragons) add(recipes, wishes, name(dragon.getEntityRegistryName()), balls(dragon.getBallSetId()));
            if (dragons.isEmpty()) add(recipes, wishes, name(list), List.of());
        });
        return recipes;
    }

    private static Map<String, List<Wish>> wishes() {
        return ZeroConfig.CLIENT.jeiWishes.get() ? DragonWishRegistry.getClientWishes() : Map.of();
    }

    private static void add(List<WishRecipe> recipes, List<Wish> wishes, Component dragon, List<ItemStack> balls) {
        for (Wish wish : wishes) {
            if (wish != null) recipes.add(new WishRecipe(text(wish, dragon), balls, WishItems.of(wish)));
        }
    }

    private static List<FormattedText> text(Wish wish, Component dragon) {
        List<FormattedText> text = new ArrayList<>(List.of(dragon));
        if (wish.getName() != null) text.add(JeiText.plain(Component.translatable(wish.getName())).withStyle(ChatFormatting.BOLD));
        if (wish.getDescription() != null) text.add(JeiText.plain(Component.translatable(wish.getDescription())));
        return text;
    }

    private static Component name(String dragon) {
        return JeiText.plain(Component.translatableWithFallback("entity.dragonminez." + dragon, Names.readable(dragon)));
    }

    private static List<ItemStack> balls(String set) {
        if (set == null) return List.of();
        Map<Integer, RegistryObject<Item>> byStar = new TreeMap<>(MainItems.getDragonBallBlockItems(set));
        return byStar.values().stream().map(ball -> new ItemStack(ball.get())).toList();
    }
}

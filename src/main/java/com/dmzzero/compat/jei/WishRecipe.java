package com.dmzzero.compat.jei;

import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.item.ItemStack;

import java.util.List;

final class WishRecipe {
    final List<FormattedText> text;
    final List<ItemStack> balls;
    final List<ItemStack> items;
    final WishLayout layout;

    WishRecipe(List<FormattedText> text, List<ItemStack> balls, List<ItemStack> items) {
        this.text = text;
        this.balls = balls;
        this.items = items;
        layout = WishLayout.of(balls.size(), items.size());
    }
}

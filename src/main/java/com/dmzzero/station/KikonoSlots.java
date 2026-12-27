package com.dmzzero.station;

import com.dmzzero.ZeroConfig;
import com.dragonminez.common.init.MainRecipes;
import com.dragonminez.server.recipes.KikonoRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

public final class KikonoSlots {
    public static final int NONE = -1;
    public static final int GRID = 36;
    public static final int OUTPUT = 47;
    private static final int PATTERN = 45;
    private static final int BASE = 46;

    private KikonoSlots() {
    }

    public static int ownSlot(Level level, ItemStack stack) {
        if (stack.isEmpty() || !ZeroConfig.read(ZeroConfig.SERVER.kikonoShiftClick, false)) return NONE;
        int slot = NONE;
        for (KikonoRecipe recipe : level.getRecipeManager().getAllRecipesFor(MainRecipes.KIKONO_TYPE.get())) {
            if (usesInGrid(recipe, stack)) return NONE;
            if (recipe.getPattern().test(stack)) slot = PATTERN;
            else if (recipe.getTemplate().test(stack)) slot = BASE;
        }
        return slot;
    }

    private static boolean usesInGrid(KikonoRecipe recipe, ItemStack stack) {
        for (Ingredient ingredient : recipe.getInputs()) {
            if (ingredient.test(stack)) return true;
        }
        return false;
    }
}

package com.dmzzero.compat.jei;

import com.dmzzero.ZeroConfig;
import com.dmzzero.station.BurnMath;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

record FuelRecipe(List<ItemStack> fuels, int ticks) {
    static List<FuelRecipe> all(IJeiRuntime runtime) {
        if (runtime == null || !ZeroConfig.CLIENT.jeiBlocks.get()) return List.of();
        Map<Integer, List<ItemStack>> byTime = new TreeMap<>(Comparator.reverseOrder());
        runtime.getRecipeManager().createRecipeLookup(RecipeTypes.FUELING).get()
                .forEach(fuel -> byTime.computeIfAbsent(fuel.getBurnTime(), time -> new ArrayList<>()).addAll(fuel.getInputs()));
        return byTime.entrySet().stream().map(same -> new FuelRecipe(same.getValue(), same.getKey())).toList();
    }

    int energy() {
        return BurnMath.energy(ticks);
    }
}

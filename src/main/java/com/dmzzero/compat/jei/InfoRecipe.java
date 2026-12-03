package com.dmzzero.compat.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.vanilla.IJeiIngredientInfoRecipe;
import mezz.jei.api.runtime.IIngredientManager;
import net.minecraft.network.chat.FormattedText;

import java.util.ArrayList;
import java.util.List;

record InfoRecipe(List<ITypedIngredient<?>> ingredients, List<FormattedText> description) implements IJeiIngredientInfoRecipe {
    static List<IJeiIngredientInfoRecipe> of(List<InfoPages.Page> pages, IIngredientManager manager) {
        List<IJeiIngredientInfoRecipe> recipes = new ArrayList<>();
        for (InfoPages.Page page : pages) {
            manager.createTypedIngredient(VanillaTypes.ITEM_STACK, page.stack()).ifPresent(stack ->
                    recipes.add(new InfoRecipe(List.of(stack), List.copyOf(page.lines()))));
        }
        return recipes;
    }

    @Override
    public List<ITypedIngredient<?>> getIngredients() {
        return ingredients;
    }

    @Override
    public List<FormattedText> getDescription() {
        return description;
    }
}

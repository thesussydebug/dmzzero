package com.dmzzero.compat.jei;

import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeRegistration;

import java.util.List;
import java.util.function.Supplier;

final class LiveRecipes<T> {
    private final RecipeType<T> type;
    private final Supplier<Object> source;
    private final Supplier<List<T>> recipes;
    private final ChangeWatch watch = new ChangeWatch();
    private List<T> shown = List.of();

    LiveRecipes(RecipeType<T> type, Supplier<Object> source, Supplier<List<T>> recipes) {
        this.type = type;
        this.source = source;
        this.recipes = recipes;
    }

    void register(IRecipeRegistration registration) {
        watch.changed(source.get());
        shown = recipes.get();
        registration.addRecipes(type, shown);
    }

    boolean changed() {
        return watch.changed(source.get());
    }

    void replace(IRecipeManager manager) {
        manager.hideRecipes(type, shown);
        shown = recipes.get();
        manager.addRecipes(type, shown);
    }

    void forget() {
        watch.forget();
        shown = List.of();
    }
}

package com.dmzzero.compat.jei;

import com.dmzzero.DMZZero;
import com.dragonminez.common.init.MainBlocks;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.VerticalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;

import java.util.List;

final class FuelCategory extends AbstractRecipeCategory<FuelRecipe> {
    static final RecipeType<FuelRecipe> TYPE = RecipeType.create(DMZZero.MOD_ID, "fuel_generator", FuelRecipe.class);
    private static final int WIDTH = 150;
    private static final int HEIGHT = 36;
    private static final int SLOT_Y = 19;
    private static final int TEXT_X = 26;

    FuelCategory(IGuiHelper gui) {
        super(TYPE, MainBlocks.FUEL_GENERATOR.get().getName(), gui.createDrawableItemLike(MainBlocks.FUEL_GENERATOR.get()), WIDTH, HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, FuelRecipe fuel, IFocusGroup focuses) {
        builder.addInputSlot(1, SLOT_Y).setStandardSlotBackground().addItemStacks(fuel.fuels());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, FuelRecipe fuel, IFocusGroup focuses) {
        builder.addAnimatedRecipeFlameWidget(fuel.ticks()).setPosition(2, 1);
        builder.addText(List.of(JeiText.energy(fuel.energy()), JeiText.burns(fuel.ticks())), WIDTH - TEXT_X, HEIGHT)
                .setPosition(TEXT_X, 0)
                .setTextAlignment(VerticalAlignment.CENTER)
                .setColor(JeiText.COLOR);
    }
}

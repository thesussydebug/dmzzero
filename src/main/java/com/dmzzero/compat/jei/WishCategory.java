package com.dmzzero.compat.jei;

import com.dmzzero.DMZZero;
import com.dragonminez.common.init.MainItems;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.placement.IPlaceable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

final class WishCategory implements IRecipeCategory<WishRecipe> {
    static final RecipeType<WishRecipe> TYPE = RecipeType.create(DMZZero.MOD_ID, "wishes", WishRecipe.class);
    private final IDrawable icon;
    private final IDrawable slot;

    WishCategory(IGuiHelper gui) {
        icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(MainItems.DBALL4_BLOCK_ITEM.get()));
        slot = gui.getSlotDrawable();
    }

    @Override
    public RecipeType<WishRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return JeiText.WISHES;
    }

    @Override
    public int getWidth() {
        return WishLayout.WIDTH;
    }

    @Override
    public int getHeight() {
        return WishLayout.HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, WishRecipe wish, IFocusGroup focuses) {
        addSlots(builder, RecipeIngredientRole.INPUT, wish.balls, wish.layout.balls(), 0);
        addSlots(builder, RecipeIngredientRole.OUTPUT, wish.items, wish.layout.items(), wish.layout.itemsY());
    }

    private void addSlots(IRecipeLayoutBuilder builder, RecipeIngredientRole role, List<ItemStack> stacks, SlotRows rows, int top) {
        for (int i = 0; i < stacks.size(); i++) {
            IRecipeSlotBuilder added = builder.addSlot(role, rows.x(i) + 1, top + rows.y(i) + 1);
            if (!rows.scrolls()) added.setBackground(slot, -1, -1);
            added.addIngredient(VanillaTypes.ITEM_STACK, stacks.get(i));
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, WishRecipe wish, IFocusGroup focuses) {
        WishLayout layout = wish.layout;
        builder.addScrollBoxWidget(WishLayout.WIDTH, layout.textHeight(), 0, layout.textY()).setContents(wish.text);
        if (layout.balls().scrolls()) scroll(builder, RecipeIngredientRole.INPUT, layout.balls(), 0);
        if (layout.items().scrolls()) scroll(builder, RecipeIngredientRole.OUTPUT, layout.items(), layout.itemsY());
    }

    private static void scroll(IRecipeExtrasBuilder builder, RecipeIngredientRole role, SlotRows rows, int top) {
        List<IRecipeSlotDrawable> slots = builder.getRecipeSlots().getSlots(role);
        IPlaceable<?> grid = builder.addScrollGridWidget(slots, SlotRows.SCROLL_COLUMNS, rows.rows());
        grid.setPosition(0, top);
    }
}

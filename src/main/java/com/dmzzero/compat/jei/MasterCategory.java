package com.dmzzero.compat.jei;

import com.dmzzero.DMZZero;
import com.dragonminez.common.init.MainItems;
import com.dragonminez.common.init.entities.MastersEntity;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.List;

final class MasterCategory implements IRecipeCategory<MasterPage> {
    static final RecipeType<MasterPage> TYPE = RecipeType.create(DMZZero.MOD_ID, "masters", MasterPage.class);
    private final MasterNpcs npcs;
    private final IDrawable icon;
    private final IDrawable slot;

    MasterCategory(MasterNpcs npcs, IGuiHelper gui) {
        this.npcs = npcs;
        icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(MainItems.WEIGHT_TURTLE_SHELL.get()));
        slot = gui.getSlotDrawable();
    }

    @Override
    public RecipeType<MasterPage> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return JeiText.MASTERS;
    }

    @Override
    public int getWidth() {
        return MasterLayout.WIDTH;
    }

    @Override
    public int getHeight() {
        return MasterLayout.HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MasterPage page, IFocusGroup focuses) {
        for (int row = 0; row < page.rows.size(); row++) {
            MasterRow line = page.rows.get(row);
            builder.addSlot(RecipeIngredientRole.OUTPUT, page.layout.slotX() + 1, page.rowTop(row) + 1)
                    .setBackground(slot, -1, -1)
                    .addIngredient(SkillEntry.TYPE, line.skill())
                    .addRichTooltipCallback((view, tooltip) -> tooltip.addAll(line.facts()));
        }
    }

    @Override
    public void draw(MasterPage page, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        drawLines(graphics, font, page.title.lines(), 0, 0);
        for (FormattedCharSequence marker : page.marker) {
            graphics.drawString(font, marker, MasterLayout.WIDTH - font.width(marker), 0, JeiText.COLOR, false);
        }
        for (int row = 0; row < page.rows.size(); row++) {
            List<FormattedCharSequence> lines = page.rows.get(row).lines();
            drawLines(graphics, font, lines, page.layout.textX(), page.rowTop(row) + MasterLayout.textOffset(lines.size()));
        }
        MastersEntity npc = page.layout.hasPicture() ? npcs.find(page.master) : null;
        if (npc != null) MasterPicture.draw(graphics, npc, page.layout);
    }

    private static void drawLines(GuiGraphics graphics, Font font, List<FormattedCharSequence> lines, int x, int y) {
        for (int line = 0; line < lines.size(); line++) {
            graphics.drawString(font, lines.get(line), x, y + line * MasterLayout.LINE, JeiText.COLOR, false);
        }
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, MasterPage page, IRecipeSlotsView slots, double mouseX, double mouseY) {
        if (page.title.cut() && mouseY < page.layout.top()) tooltip.add(page.title.name());
    }
}

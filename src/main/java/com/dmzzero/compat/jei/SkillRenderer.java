package com.dmzzero.compat.jei;

import com.mojang.blaze3d.systems.RenderSystem;
import mezz.jei.api.ingredients.IIngredientRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.TooltipFlag;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

final class SkillRenderer implements IIngredientRenderer<SkillEntry> {
    private static final int SIZE = 16;
    private static final int DMZ_ICON_SIZE = 18;
    private static final int PLATE = 0xFF303030;
    private static final int WHITE = 0xFFFFFF;
    private final Map<SkillEntry, Optional<ResourceLocation>> icons = new HashMap<>();
    private final Map<SkillEntry, String> initials = new HashMap<>();

    @Override
    public void render(GuiGraphics graphics, SkillEntry skill) {
        Optional<ResourceLocation> icon = icons.computeIfAbsent(skill, SkillRenderer::icon);
        if (icon.isPresent()) drawIcon(graphics, icon.get());
        else drawInitials(graphics, initials.computeIfAbsent(skill, SkillRenderer::initials));
    }

    private static Optional<ResourceLocation> icon(SkillEntry skill) {
        if (skill.technique()) return Optional.empty();
        return Stream.of("icons", "radial")
                .map(folder -> new ResourceLocation("dragonminez", "textures/gui/" + folder + "/" + Names.path(skill.id()) + ".png"))
                .filter(file -> Minecraft.getInstance().getResourceManager().getResource(file).isPresent())
                .findFirst();
    }

    private static String initials(SkillEntry skill) {
        String letters = Names.initials(skill.name().getString());
        return Minecraft.getInstance().font.width(letters) > SIZE - 2 ? Names.start(letters, 1) : letters;
    }

    private static void drawIcon(GuiGraphics graphics, ResourceLocation icon) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(icon, 0, 0, SIZE, SIZE, 0, 0, DMZ_ICON_SIZE, DMZ_ICON_SIZE, DMZ_ICON_SIZE, DMZ_ICON_SIZE);
        RenderSystem.disableBlend();
    }

    private static void drawInitials(GuiGraphics graphics, String letters) {
        Font font = Minecraft.getInstance().font;
        graphics.fill(0, 0, SIZE, SIZE, PLATE);
        graphics.drawString(font, letters, (SIZE - font.width(letters) + 1) / 2, (SIZE - font.lineHeight) / 2 + 1, WHITE, false);
    }

    @Override
    public List<Component> getTooltip(SkillEntry skill, TooltipFlag flag) {
        return List.of(skill.name());
    }
}

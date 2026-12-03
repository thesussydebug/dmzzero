package com.dmzzero.compat.jei;

import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.subtypes.UidContext;
import net.minecraft.resources.ResourceLocation;

final class SkillHelper implements IIngredientHelper<SkillEntry> {
    @Override
    public IIngredientType<SkillEntry> getIngredientType() {
        return SkillEntry.TYPE;
    }

    @Override
    public String getDisplayName(SkillEntry skill) {
        return skill.name().getString();
    }

    @Override
    public String getUniqueId(SkillEntry skill, UidContext context) {
        return "dragonminez:" + skill.kind() + "/" + skill.id();
    }

    @Override
    public ResourceLocation getResourceLocation(SkillEntry skill) {
        return new ResourceLocation("dragonminez", skill.kind() + "/" + Names.path(skill.id()));
    }

    @Override
    public SkillEntry copyIngredient(SkillEntry skill) {
        return skill;
    }

    @Override
    public String getErrorInfo(SkillEntry skill) {
        return String.valueOf(skill);
    }
}

package com.dmzzero.compat.jei;

import mezz.jei.api.ingredients.IIngredientType;
import net.minecraft.network.chat.Component;

record SkillEntry(String id, boolean technique) {
    static final IIngredientType<SkillEntry> TYPE = () -> SkillEntry.class;

    static SkillEntry of(SkillOffer offer) {
        return new SkillEntry(offer.skill(), offer.technique());
    }

    String kind() {
        return technique ? "technique" : "skill";
    }

    Component name() {
        return JeiText.plain(Component.translatableWithFallback(kind() + ".dragonminez." + id, Names.readable(id)));
    }
}

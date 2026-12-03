package com.dmzzero.compat.jei;

import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.runtime.IIngredientManager;

import java.util.List;

final class LiveSkills {
    private List<SkillEntry> listed = List.of();

    void register(IModIngredientRegistration registration, List<SkillEntry> skills) {
        listed = skills;
        registration.register(SkillEntry.TYPE, skills, new SkillHelper(), new SkillRenderer());
    }

    void replace(IIngredientManager manager, List<SkillEntry> skills) {
        List<SkillEntry> gone = Differences.missing(listed, skills);
        List<SkillEntry> added = Differences.missing(skills, listed);
        if (!gone.isEmpty()) manager.removeIngredientsAtRuntime(SkillEntry.TYPE, gone);
        if (!added.isEmpty()) manager.addIngredientsAtRuntime(SkillEntry.TYPE, added);
        listed = skills;
    }
}

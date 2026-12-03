package com.dmzzero.compat.jei;

import java.util.List;

interface SkillPrices {
    boolean isTechnique(String skill);

    boolean isForm(String skill);

    List<Integer> costs(String skill);

    List<String> allowedRaces(String skill);

    List<String> races();

    List<Integer> formCosts(String race, String skill);
}

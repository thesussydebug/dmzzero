package com.dmzzero.compat.jei;

import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.RaceCharacterConfig;
import com.dragonminez.common.config.SkillsConfig;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

final class DmzSkillPrices implements SkillPrices {
    private final SkillsConfig config = ConfigManager.getSkillsConfig();
    private final List<String> races = ConfigManager.getLoadedRaces();

    Map<String, List<String>> lists() {
        Map<String, List<String>> lists = config.getSkillOfferings();
        return lists == null ? Map.of() : lists;
    }

    @Override
    public boolean isTechnique(String skill) {
        return config.isTechniqueSkill(skill);
    }

    @Override
    public boolean isForm(String skill) {
        return config.getFormSkills().contains(skill.toLowerCase(Locale.ROOT));
    }

    @Override
    public List<Integer> costs(String skill) {
        SkillsConfig.SkillCosts costs = config.getSkills().get(skill);
        return costs == null ? null : costs.getCosts();
    }

    @Override
    public List<String> allowedRaces(String skill) {
        SkillsConfig.SkillCosts costs = config.getSkillCosts(skill);
        return costs == null ? null : costs.getAllowedRaces();
    }

    @Override
    public List<String> races() {
        return races;
    }

    @Override
    public List<Integer> formCosts(String race, String skill) {
        RaceCharacterConfig character = ConfigManager.getRaceCharacter(race);
        return character == null || !character.hasFormSkill(skill) ? null : Arrays.asList(character.getFormSkillTpCosts(skill));
    }

    Component describeRaces(SkillOffer offer) {
        Component races = isForm(offer.skill()) ? Component.literal(offer.races().stream().map(DmzSkillPrices::raceName).collect(Collectors.joining(", ")))
                : config.describeAllowedRaces(offer.skill());
        return JeiText.plain(Component.translatable("gui.dragonminez.technique.races").append(": ").append(races));
    }

    private static String raceName(String race) {
        return Component.translatableWithFallback("race.dragonminez." + race, Names.readable(race)).getString();
    }
}

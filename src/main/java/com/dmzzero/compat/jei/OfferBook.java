package com.dmzzero.compat.jei;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

final class OfferBook {
    static final Set<String> NO_SKILL_MENU = Set.of("karin", "guru", "dende", "enma", "baba", "popo", "gero", "toribot",
            "babidi", "grandkai", "otherworld_announcer", "world_tournament_announcer");
    private static final String SHARED_LIST = "default";
    private static final String EVERY_RACE = "all";

    private OfferBook() {
    }

    static List<MasterOffers> of(Map<String, List<String>> lists, Collection<String> masters, SkillPrices prices) {
        List<MasterOffers> book = new ArrayList<>();
        taught(lists, masters).forEach((master, skills) -> {
            List<SkillOffer> offers = offers(skills, prices);
            if (!offers.isEmpty()) book.add(new MasterOffers(master, offers));
        });
        return book;
    }

    private static Map<String, List<String>> taught(Map<String, List<String>> lists, Collection<String> masters) {
        Map<String, List<String>> taught = new TreeMap<>();
        lists.forEach((master, skills) -> {
            if (hasSkillMenu(master)) taught.put(master, skills == null ? List.of() : skills);
        });
        List<String> shared = lists.get(SHARED_LIST);
        if (shared == null) return taught;
        for (String master : masters) {
            if (hasSkillMenu(master)) taught.putIfAbsent(master, shared);
        }
        return taught;
    }

    private static boolean hasSkillMenu(String master) {
        return !master.equals(SHARED_LIST) && master.equals(master.toLowerCase(Locale.ROOT)) && !NO_SKILL_MENU.contains(master);
    }

    private static List<SkillOffer> offers(List<String> skills, SkillPrices prices) {
        List<SkillOffer> offers = new ArrayList<>();
        for (String skill : new LinkedHashSet<>(skills)) {
            if (skill == null || skill.isBlank()) continue;
            if (prices.isForm(skill)) offers.addAll(formOffers(skill, prices));
            else offers.add(new SkillOffer(skill, prices.isTechnique(skill), firstCost(prices.costs(skill)), limits(prices.allowedRaces(skill))));
        }
        return offers;
    }

    private static List<SkillOffer> formOffers(String skill, SkillPrices prices) {
        List<String> races = prices.races();
        List<String> limits = limits(prices.allowedRaces(skill));
        Map<Integer, List<String>> racesByCost = new LinkedHashMap<>();
        for (String race : races) {
            List<Integer> costs = prices.formCosts(race, skill);
            boolean allowed = limits.isEmpty() || limits.stream().anyMatch(race::equalsIgnoreCase);
            if (costs != null && allowed) racesByCost.computeIfAbsent(firstCost(costs), cost -> new ArrayList<>()).add(race);
        }
        List<SkillOffer> offers = new ArrayList<>();
        racesByCost.forEach((cost, who) -> offers.add(new SkillOffer(skill, false, cost, who.size() == races.size() ? List.of() : List.copyOf(who))));
        return offers;
    }

    static int firstCost(List<Integer> costs) {
        Integer first = costs == null || costs.isEmpty() ? null : costs.get(0);
        return first == null || first < 0 || first == Integer.MAX_VALUE ? SkillOffer.NO_COST : first;
    }

    static List<String> limits(List<String> allowedRaces) {
        if (allowedRaces == null || allowedRaces.stream().anyMatch(EVERY_RACE::equalsIgnoreCase)) return List.of();
        return allowedRaces.stream().filter(race -> race != null && !race.isBlank()).toList();
    }
}

package com.dmzzero.status;

import com.dmzzero.impact.ImpactLookup;
import com.dmzzero.impact.ImpactProfile;
import com.dmzzero.impact.ImpactProfiles;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.FormConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.LinkedHashMap;
import java.util.Map;

final class FormReport {
    private static final Map<String, Integer> EFFECTS = effects();

    private FormReport() {
    }

    static JsonObject forms() {
        JsonObject out = new JsonObject();
        for (String race : ConfigManager.getLoadedRaces()) {
            Map<String, FormConfig> groups = ConfigManager.getAllFormsForRace(race);
            if (groups != null) out.add(race, groups(race, groups, false));
        }
        return out;
    }

    static JsonObject stackForms() {
        return groups("", ConfigManager.getAllStackForms(), true);
    }

    private static JsonObject groups(String race, Map<String, FormConfig> groups, boolean stack) {
        JsonObject out = new JsonObject();
        groups.forEach((name, group) -> {
            if (group != null) out.add(name, group(race, name, group, stack));
        });
        return out;
    }

    private static JsonObject group(String race, String name, FormConfig group, boolean stack) {
        JsonObject out = new JsonObject();
        group.getForms().forEach((form, data) -> {
            ImpactProfile profile = ImpactLookup.profile(race, name, data, stack);
            if (profile == null) return;
            out.add(form, form(profile, stack ? ImpactProfiles.knownStack(name, form) : ImpactProfiles.known(race, form)));
        });
        return out;
    }

    static JsonObject form(ImpactProfile profile, boolean known) {
        JsonObject out = new JsonObject();
        out.addProperty("tier", profile.tier());
        out.addProperty("known", known);
        JsonArray effects = new JsonArray();
        EFFECTS.forEach((effect, flag) -> {
            if (profile.has(flag)) effects.add(effect);
        });
        out.add("effects", effects);
        return out;
    }

    private static Map<String, Integer> effects() {
        Map<String, Integer> out = new LinkedHashMap<>();
        out.put("flicker", ImpactProfile.FLICKER);
        out.put("lightning", ImpactProfile.LIGHTNING);
        out.put("cracks", ImpactProfile.CRACKS);
        out.put("quake", ImpactProfile.QUAKE);
        out.put("light", ImpactProfile.LIGHT);
        out.put("shockwave", ImpactProfile.SHOCKWAVE);
        out.put("dark", ImpactProfile.DARK);
        out.put("calm", ImpactProfile.CALM);
        return out;
    }
}

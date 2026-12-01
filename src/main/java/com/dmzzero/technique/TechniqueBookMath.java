package com.dmzzero.technique;

import com.dmzzero.callout.CalloutMath;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class TechniqueBookMath {
    private TechniqueBookMath() {
    }

    public static int price(float tpCost, double factor) {
        double tp = Math.max(0, Math.round(tpCost)) * factor;
        return tp > 0 ? (int) Math.min(Integer.MAX_VALUE, Math.round(tp)) : 0;
    }

    public static String shown(String name, String id) {
        String clean = CalloutMath.clean(name);
        return clean == null ? id : clean;
    }

    public static Map<String, String> shown(Map<String, String> namesById) {
        Map<String, String> out = new TreeMap<>();
        namesById.forEach((id, name) -> out.put(id, shown(name, id)));
        return out;
    }

    public static List<String> choices(Map<String, String> shownById) {
        List<String> out = new ArrayList<>();
        shownById.forEach((id, name) -> out.add(shared(shownById, name) ? id : name));
        Collections.sort(out);
        return out;
    }

    public static String find(Map<String, String> shownById, String wanted) {
        if (shownById.containsKey(wanted)) return wanted;
        if (shared(shownById, wanted)) return null;
        return shownById.entrySet().stream().filter(e -> e.getValue().equalsIgnoreCase(wanted)).map(Map.Entry::getKey).findFirst().orElse(null);
    }

    private static boolean shared(Map<String, String> shownById, String name) {
        return shownById.values().stream().filter(name::equalsIgnoreCase).count() > 1;
    }
}

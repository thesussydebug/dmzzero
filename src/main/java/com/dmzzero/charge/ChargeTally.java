package com.dmzzero.charge;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

public final class ChargeTally {
    private final Map<UUID, Paid> paid = new HashMap<>();

    private record Paid(String technique, float ki) {
    }

    public void add(UUID who, String technique, float ki) {
        if (technique == null || technique.isEmpty() || !(ki > 0f)) return;
        Paid before = paid.get(who);
        float total = before != null && before.technique.equals(technique) ? before.ki + ki : ki;
        paid.put(who, new Paid(technique, total));
    }

    public float take(UUID who, String technique) {
        Paid p = paid.remove(who);
        return p != null && p.technique.equals(technique) ? p.ki : 0f;
    }

    public void keepCharging(Function<UUID, String> charging) {
        paid.entrySet().removeIf(e -> !e.getValue().technique.equals(charging.apply(e.getKey())));
    }

    public void forget(UUID who) {
        paid.remove(who);
    }

    public void clear() {
        paid.clear();
    }

    public boolean isEmpty() {
        return paid.isEmpty();
    }

    public int size() {
        return paid.size();
    }

    public static float back(float paid, double share) {
        if (!(paid > 0f) || !(share > 0)) return 0f;
        return (float) (paid * Math.min(1.0, share));
    }
}

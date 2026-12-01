package com.dmzzero.sleep;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public final class BubbleWatch<K, V> {
    private Map<K, V> asleep = new HashMap<>();

    public List<Map.Entry<K, V>> woken(Map<K, V> now, Predicate<K> stillHere) {
        List<Map.Entry<K, V>> woken = new ArrayList<>();
        for (Map.Entry<K, V> sleeper : asleep.entrySet()) {
            if (!now.containsKey(sleeper.getKey()) && stillHere.test(sleeper.getKey())) woken.add(sleeper);
        }
        asleep = new HashMap<>(now);
        return woken;
    }

    public void clear() {
        asleep = new HashMap<>();
    }
}

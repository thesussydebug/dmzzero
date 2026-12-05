package com.dmzzero.technique;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

public final class PinOrder {
    public static final String NEW_TECHNIQUE_ENTRY = "__new_skill__";

    private PinOrder() {
    }

    public static boolean techniqueList(Collection<?> entries) {
        return entries.contains(NEW_TECHNIQUE_ENTRY);
    }

    public static boolean pinnable(String entry) {
        return entry != null && !entry.isBlank() && !menuEntry(entry);
    }

    public static void pinnedFirst(List<String> entries, Set<String> pinned) {
        int fixed = 0;
        while (fixed < entries.size() && menuEntry(entries.get(fixed))) fixed++;
        List<String> rest = entries.subList(fixed, entries.size());
        List<String> ordered = new ArrayList<>(rest.size());
        for (String entry : rest) if (pinned.contains(entry)) ordered.add(entry);
        for (String entry : rest) if (!pinned.contains(entry)) ordered.add(entry);
        for (int i = 0; i < ordered.size(); i++) rest.set(i, ordered.get(i));
    }

    private static boolean menuEntry(String entry) {
        return entry.startsWith("__") && entry.endsWith("__");
    }
}

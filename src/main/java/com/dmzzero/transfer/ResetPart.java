package com.dmzzero.transfer;

import net.minecraft.nbt.CompoundTag;

import java.util.List;
import java.util.Locale;
import java.util.Set;

public enum ResetPart {
    POTENTIAL("potential", "awakened", "potentialLog"),
    RIVAL("rival"),
    RECORDS("duels", "battles"),
    DIARY("diary", "formTime"),
    CHAMBER("chamberTicks", "chamberWishedDays", "chamberVisit"),
    ALL;

    public static final Set<String> PLACES = Set.of("chamberReturn", "realmReturn");

    private final List<String> keys;

    ResetPart(String... keys) {
        this.keys = List.of(keys);
    }

    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }

    public List<String> keys() {
        return keys;
    }

    public CompoundTag reset(CompoundTag zero) {
        CompoundTag out = zero.copy();
        List<String> gone = this == ALL ? List.copyOf(out.getAllKeys()) : keys;
        for (String key : gone) if (!PLACES.contains(key)) out.remove(key);
        return out;
    }

    public static ResetPart of(String word) {
        for (ResetPart part : values()) if (part.word().equals(word)) return part;
        return null;
    }

    public static CompoundTag arriving(CompoundTag incoming, CompoundTag here) {
        CompoundTag out = incoming.copy();
        for (String key : PLACES) {
            out.remove(key);
            if (here.contains(key)) out.put(key, here.get(key).copy());
        }
        return out;
    }
}

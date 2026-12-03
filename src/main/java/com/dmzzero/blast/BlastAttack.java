package com.dmzzero.blast;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

public interface BlastAttack {
    String name();

    int slot();

    String english();

    default String key() {
        return "dmzzero.settings.blast." + name().toLowerCase(Locale.ROOT);
    }

    static String english(int slot) {
        return "Technique slot " + (slot + 1);
    }

    static <A extends BlastAttack> List<A> choices(A[] all, A current, Predicate<A> usable) {
        return Arrays.stream(all).filter(a -> a == current || usable.test(a)).toList();
    }

    static <A extends BlastAttack> A next(List<A> choices, A current, int direction) {
        return choices.get(Math.floorMod(choices.indexOf(current) + direction, choices.size()));
    }
}

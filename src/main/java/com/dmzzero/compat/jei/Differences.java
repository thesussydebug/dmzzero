package com.dmzzero.compat.jei;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class Differences {
    private Differences() {
    }

    static <T> List<T> missing(List<T> from, List<T> in) {
        Set<T> present = new HashSet<>(in);
        return from.stream().filter(one -> !present.contains(one)).toList();
    }
}

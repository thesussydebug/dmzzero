package com.dmzzero.compat.jei;

import java.util.Locale;

final class Names {
    private Names() {
    }

    static String readable(String key) {
        StringBuilder name = new StringBuilder();
        for (String word : key.split("[_ ]+")) {
            if (word.isEmpty()) continue;
            if (!name.isEmpty()) name.append(' ');
            name.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return name.isEmpty() ? key : name.toString();
    }

    static String initials(String name) {
        String[] words = name.replaceAll("[^\\p{L}\\p{N} ]", "").trim().split(" +");
        return words.length > 1 ? start(words[0], 1) + start(words[1], 1) : start(words[0], 2);
    }

    static String start(String word, int letters) {
        int[] codePoints = word.codePoints().limit(letters).toArray();
        return new String(codePoints, 0, codePoints.length);
    }

    static String path(String id) {
        return id.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9/._-]", "_");
    }
}

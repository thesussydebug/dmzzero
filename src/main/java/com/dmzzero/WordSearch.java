package com.dmzzero;

import java.util.Locale;

/** A menu's search: every word typed must be in a line's text, in any order and either case. */
public final class WordSearch {
    private final String[] words;

    private WordSearch(String[] words) {
        this.words = words;
    }

    public static WordSearch of(String query) {
        String typed = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return new WordSearch(typed.isEmpty() ? new String[0] : typed.split("\\s+"));
    }

    /** True for every line when nothing was typed. */
    public boolean matches(String text) {
        String t = text == null ? "" : text.toLowerCase(Locale.ROOT);
        for (String word : words) if (!t.contains(word)) return false;
        return true;
    }
}

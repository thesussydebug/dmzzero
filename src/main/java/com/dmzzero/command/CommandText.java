package com.dmzzero.command;

import java.util.ArrayList;
import java.util.List;

public final class CommandText {
    private CommandText() {
    }

    public static String prefill(String usage) {
        List<String> kept = new ArrayList<>();
        for (String word : usage.trim().split(" +")) {
            if (word.startsWith("<") || word.startsWith("[") || word.contains("|")) break;
            kept.add(word);
        }
        return String.join(" ", kept) + " ";
    }

    public static String label(String literal, boolean ops, boolean shared) {
        String base = "sc".equals(literal) ? "/sc" : "/dmzzero " + literal;
        return ops && shared ? base + " (ops)" : base;
    }

    public static String ours(List<String> nodes, String rest) {
        if (nodes.isEmpty()) return null;
        String root = nodes.get(0);
        if ("sc".equals(root)) return root;
        if (!"dmzzero".equals(root)) return null;
        if (nodes.size() > 1) return nodes.get(1);
        String word = rest.trim().split(" +", 2)[0];
        return word.isEmpty() ? null : word;
    }

    public static String comment(String summary, boolean ops) {
        return summary + (ops ? ". Level 2 is ops, 4 the console." : ". Level 0 is everyone, 2 is ops.");
    }
}

package com.dmzzero.blast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public record BlastStyle(BlastTap tap, BlastHold hold, boolean ownColors, String inside, String edge) {

    public String encode() {
        return tap.name() + " " + hold.name() + " " + ownColors + " " + inside + " " + edge;
    }

    public static Optional<BlastStyle> decode(String text) {
        String[] parts = text.trim().split("\\s+");
        if (parts.length != 5 || !BlastColor.valid(parts[3]) || !BlastColor.valid(parts[4])) return Optional.empty();
        if (!parts[2].equals("true") && !parts[2].equals("false")) return Optional.empty();
        try {
            return Optional.of(new BlastStyle(BlastTap.valueOf(parts[0]), BlastHold.valueOf(parts[1]), Boolean.parseBoolean(parts[2]), parts[3], parts[4]));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public static Map<String, BlastStyle> readForms(List<String> lines) {
        Map<String, BlastStyle> out = new LinkedHashMap<>();
        for (String line : lines) {
            String trimmed = line.trim();
            int space = trimmed.indexOf(' ');
            if (space <= 0) continue;
            String form = trimmed.substring(0, space);
            decode(trimmed.substring(space + 1)).ifPresent(style -> out.put(form, style));
        }
        return out;
    }

    public static List<String> writeForms(Map<String, BlastStyle> forms) {
        List<String> out = new ArrayList<>(forms.size());
        forms.forEach((form, style) -> out.add(form + " " + style.encode()));
        return out;
    }
}

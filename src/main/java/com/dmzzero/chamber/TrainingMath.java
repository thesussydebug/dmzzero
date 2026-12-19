package com.dmzzero.chamber;

import com.dmzzero.WordSearch;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

public final class TrainingMath {
    public static final int KEEP = 48;
    public static final String QUEST = "quest";
    public static final String KILL = "kill";
    private static final String KILL_PREFIX = KILL + "/";
    private static final String QUEST_PREFIX = QUEST + "/";
    private static final double SIDE_STEP = 3.0;
    private static final double SMALLEST_CUT = 1e-12;
    private static final long AFTER_EVERY_SAGA = Long.MAX_VALUE / 4;

    private TrainingMath() {
    }

    public static boolean zeroTrains(boolean ultraTrains, TrainingOwner owner) {
        return !ultraTrains || owner == TrainingOwner.ZERO;
    }

    public record Beaten(String id, double health, double melee, double ki, int times) {
    }

    public record Id(String kind, String what, int index) {
        public static Id parse(String text) {
            if (text == null) return null;
            String t = text.trim();
            if (t.startsWith(KILL_PREFIX) && t.length() > KILL_PREFIX.length()) return new Id(KILL, t.substring(KILL_PREFIX.length()), 0);
            if (!t.startsWith(QUEST_PREFIX)) return null;
            int slash = t.lastIndexOf('/');
            boolean noQuestName = slash <= QUEST_PREFIX.length();
            if (noQuestName) return null;
            try {
                int index = Integer.parseInt(t.substring(slash + 1));
                return index < 0 ? null : new Id(QUEST, t.substring(QUEST_PREFIX.length(), slash), index);
            } catch (NumberFormatException e) {
                return null;
            }
        }

        public String text() {
            return KILL.equals(kind) ? KILL_PREFIX + what : QUEST_PREFIX + what + "/" + index;
        }
    }

    public record QuestPlace(int saga, int quest) {
    }

    public static List<Beaten> add(List<Beaten> log, Beaten beaten) {
        return add(log, beaten, KEEP);
    }

    public static List<Beaten> add(List<Beaten> log, Beaten beaten, int keep) {
        Beaten merged = beaten;
        for (Beaten e : log) {
            if (!e.id().equals(beaten.id())) continue;
            boolean stronger = beaten.health() >= e.health();
            merged = new Beaten(e.id(), Math.max(e.health(), beaten.health()), stronger ? beaten.melee() : e.melee(),
                    stronger ? beaten.ki() : e.ki(), e.times() + Math.max(1, beaten.times()));
        }
        List<Beaten> out = new ArrayList<>(Math.min(keep, log.size() + 1));
        out.add(merged);
        for (Beaten e : log) {
            if (out.size() >= keep) break;
            if (!e.id().equals(beaten.id())) out.add(e);
        }
        return out;
    }

    public static double[] inFront(double x, double z, float yaw, double distance, int index) {
        double rad = Math.toRadians(yaw);
        double side = index == 0 ? 0.0 : ((index + 1) / 2) * (index % 2 == 1 ? -SIDE_STEP : SIDE_STEP);
        return new double[]{x - Math.sin(rad) * distance + Math.cos(rad) * side, z + Math.cos(rad) * distance + Math.sin(rad) * side};
    }

    private static int clamp(int percent) {
        return Math.max(0, Math.min(100, percent));
    }

    public static int tp(int gain, int percent) {
        if (gain <= 0) return gain;
        return (int) Math.round(gain * clamp(percent) / 100.0);
    }

    public static double mastery(double before, double after, int percent) {
        return after <= before ? after : before + (after - before) * clamp(percent) / 100.0;
    }

    public static Map<String, Double> cuts(Map<String, Double> before, Map<String, Double> afterWithLinkedForms, int percent) {
        Map<String, Double> out = new HashMap<>();
        for (Map.Entry<String, Double> e : afterWithLinkedForms.entrySet()) {
            double kept = mastery(before.getOrDefault(e.getKey(), 0.0), e.getValue(), percent);
            if (e.getValue() - kept > SMALLEST_CUT) out.put(e.getKey(), e.getValue() - kept);
        }
        return out;
    }

    public static List<String> inStoryOrder(Collection<String> finished, Map<String, QuestPlace> places) {
        List<String> sorted = new ArrayList<>(finished);
        Map<String, Integer> finishedAt = new HashMap<>();
        for (int i = 0; i < sorted.size(); i++) finishedAt.put(sorted.get(i), i);
        sorted.sort(Comparator.<String>comparingLong(q -> places.containsKey(q) ? places.get(q).saga() : AFTER_EVERY_SAGA)
                .thenComparingLong(q -> places.containsKey(q) ? places.get(q).quest() : finishedAt.get(q)));
        return sorted;
    }

    public static List<String> story(Map<String, String> follows) {
        Map<String, List<String>> next = new HashMap<>();
        List<String> starts = new ArrayList<>();
        for (Map.Entry<String, String> e : follows.entrySet()) {
            String before = e.getValue();
            if (before == null || before.isBlank() || before.equals(e.getKey()) || !follows.containsKey(before)) starts.add(e.getKey());
            else next.computeIfAbsent(before, k -> new ArrayList<>()).add(e.getKey());
        }
        Map<String, Integer> length = new HashMap<>();
        for (String saga : follows.keySet()) length.put(saga, walk(saga, next, new HashSet<>(), new ArrayList<>()).size());
        next.values().forEach(list -> list.sort(Comparator.<String>comparingInt(length::get).thenComparing(Comparator.naturalOrder())));
        starts.sort(Comparator.<String>comparingInt(length::get).reversed().thenComparing(Comparator.naturalOrder()));
        Set<String> seen = new HashSet<>();
        List<String> out = new ArrayList<>();
        for (String start : starts) walk(start, next, seen, out);
        addLoops(follows, next, seen, out);
        return out;
    }

    private static void addLoops(Map<String, String> follows, Map<String, List<String>> next, Set<String> seen, List<String> out) {
        follows.keySet().stream().filter(s -> !seen.contains(s)).sorted().forEach(s -> walk(s, next, seen, out));
    }

    private static List<String> walk(String saga, Map<String, List<String>> next, Set<String> seen, List<String> out) {
        if (seen.add(saga)) {
            out.add(saga);
            for (String after : next.getOrDefault(saga, List.of())) walk(after, next, seen, out);
        }
        return out;
    }

    public record Group<T>(String saga, List<T> items) {
    }

    public static <T> List<Group<T>> group(List<T> items, Function<T, String> sagaOf, List<String> order) {
        Map<String, List<T>> by = new LinkedHashMap<>();
        order.forEach(s -> by.put(s, new ArrayList<>()));
        List<T> rest = new ArrayList<>();
        for (T item : items) {
            String saga = sagaOf.apply(item);
            List<T> into = saga == null ? null : by.get(saga);
            (into == null ? rest : into).add(item);
        }
        List<Group<T>> out = new ArrayList<>();
        by.forEach((saga, list) -> {
            if (!list.isEmpty()) out.add(new Group<>(saga, List.copyOf(list)));
        });
        if (!rest.isEmpty()) out.add(new Group<>(null, List.copyOf(rest)));
        return out;
    }

    public record Shown<S, F>(S section, List<F> foes) {
    }

    public static <S, F> List<Shown<S, F>> filter(List<S> sections, Function<S, List<F>> foesOf, Function<S, String> header,
                                                  Function<F, String> text, String query) {
        WordSearch search = WordSearch.of(query);
        List<Shown<S, F>> out = new ArrayList<>();
        for (S section : sections) {
            List<F> foes = foesOf.apply(section);
            if (search.matches(header.apply(section))) {
                out.add(new Shown<>(section, foes));
                continue;
            }
            List<F> found = new ArrayList<>();
            for (F foe : foes) if (search.matches(text.apply(foe))) found.add(foe);
            if (!found.isEmpty()) out.add(new Shown<>(section, found));
        }
        return out;
    }
}

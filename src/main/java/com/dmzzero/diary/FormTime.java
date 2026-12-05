package com.dmzzero.diary;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class FormTime {
    public static final int SECONDS_PER_MINUTE = 60;
    public static final int MINUTES_PER_HOUR = 60;
    public static final int MAX_FORMS = 64;

    private long day;
    private Map<String, Long> today;
    private Map<String, Long> yesterday;

    public FormTime(long day, Map<String, Long> today, Map<String, Long> yesterday) {
        this.day = day;
        this.today = clean(today);
        this.yesterday = clean(yesterday);
    }

    private static Map<String, Long> clean(Map<String, Long> in) {
        Map<String, Long> out = new LinkedHashMap<>();
        if (in == null) return out;
        in.forEach((form, seconds) -> {
            if (form != null && !form.isEmpty() && seconds != null && seconds > 0 && out.size() < MAX_FORMS) out.put(form, seconds);
        });
        return out;
    }

    public void roll(long now) {
        if (now <= day) return;
        yesterday = now == day + 1 ? today : new LinkedHashMap<>();
        today = new LinkedHashMap<>();
        day = now;
    }

    public void add(long now, String form, long seconds) {
        if (form == null || form.isEmpty() || seconds <= 0) return;
        roll(now);
        if (!today.containsKey(form) && today.size() >= MAX_FORMS) return;
        today.merge(form, seconds, FormTime::sum);
    }

    private static long sum(long a, long b) {
        return a > Long.MAX_VALUE - b ? Long.MAX_VALUE : a + b;
    }

    public long day() {
        return day;
    }

    public Map<String, Long> today() {
        return new LinkedHashMap<>(today);
    }

    public Map<String, Long> yesterday() {
        return new LinkedHashMap<>(yesterday);
    }

    public List<String> forms() {
        List<String> out = new ArrayList<>(today.keySet());
        for (String form : yesterday.keySet()) if (!out.contains(form)) out.add(form);
        out.sort(Comparator.comparingLong((String f) -> today.getOrDefault(f, 0L)).reversed()
                .thenComparing(Comparator.comparingLong((String f) -> yesterday.getOrDefault(f, 0L)).reversed()));
        return out;
    }

    public static long[] hoursMinutes(long seconds) {
        long minutes = Math.max(0, seconds) / SECONDS_PER_MINUTE;
        return new long[]{minutes / MINUTES_PER_HOUR, minutes % MINUTES_PER_HOUR};
    }
}

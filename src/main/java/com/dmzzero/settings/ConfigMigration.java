package com.dmzzero.settings;

import com.electronwill.nightconfig.core.Config;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ConfigMigration {
    public static final int CURRENT = 4;
    static final String BEFORE_VERSIONS = "DMZ Zero 0.18.1 or older";

    public static final List<Step> SERVER = List.of(
            new Step(4, List.of(new NewDefault("server.messages.newsRange", 64, 0))));
    public static final List<Step> CLIENT = List.of();

    private ConfigMigration() {
    }

    public sealed interface Change permits Moved, NewDefault {
        String applyTo(Config file);
    }

    public record Moved(String from, String to) implements Change {
        @Override
        public String applyTo(Config file) {
            if (!file.contains(from)) return null;
            Object value = file.remove(from);
            if (file.contains(to)) return null;
            file.set(to, value);
            return from + " moved to " + to;
        }
    }

    public record NewDefault(String path, Object before, Object after) implements Change {
        @Override
        public String applyTo(Config file) {
            if (!same(file.get(path), before)) return null;
            file.set(path, after);
            return path + " went from the old default " + before + " to the new default " + after;
        }
    }

    public record Step(int version, List<Change> changes) {
    }

    public record Result(int from, int to, List<String> changes) {
        public boolean untouched() {
            return from == to && changes.isEmpty();
        }

        public boolean newer() {
            return from > to;
        }

        public boolean needsBackup() {
            return newer() || !changes.isEmpty();
        }
    }

    public static Result migrate(Config file, List<Step> steps) {
        return migrate(file, steps, CURRENT);
    }

    static Result migrate(Config file, List<Step> steps, int current) {
        int from = version(file);
        List<String> changes = new ArrayList<>();
        for (Step step : steps) {
            if (step.version() <= from || step.version() > current) continue;
            for (Change change : step.changes()) {
                String done = change.applyTo(file);
                if (done != null) changes.add(done);
            }
        }
        if (from == 0 && !file.contains(ConfigHeader.CREATED_BY)) file.set(ConfigHeader.CREATED_BY, BEFORE_VERSIONS);
        file.set(ConfigHeader.VERSION, current);
        return new Result(from, current, changes);
    }

    static int version(Config file) {
        return file.get(ConfigHeader.VERSION) instanceof Integer v && v > 0 ? v : 0;
    }

    static boolean same(Object value, Object expected) {
        if (value instanceof Number a && expected instanceof Number b) return a.doubleValue() == b.doubleValue();
        return Objects.equals(value, expected);
    }
}

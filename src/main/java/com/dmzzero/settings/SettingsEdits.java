package com.dmzzero.settings;

import com.dmzzero.DMZZero;
import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import com.electronwill.nightconfig.core.io.ParsingException;
import com.electronwill.nightconfig.core.io.WritingException;
import com.electronwill.nightconfig.core.io.WritingMode;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ConfigTracker;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Supplier;

public final class SettingsEdits {
    private static final long BUSY_PAUSE_NANOS = 1_000_000L;
    private static final long BUSY_GIVE_UP_NANOS = 1_000_000_000L;

    private final Supplier<CommentedFileConfig> config;
    private final List<SettingsTree.Item> all;
    private final Map<SettingsTree.Item, Object> pending = new LinkedHashMap<>();

    SettingsEdits(ForgeConfigSpec spec, Supplier<CommentedFileConfig> config) {
        this.config = config;
        this.all = SettingsTree.of(spec);
    }

    public static SettingsEdits of(ForgeConfigSpec spec, String file) {
        return new SettingsEdits(spec, () -> (CommentedFileConfig) ConfigTracker.INSTANCE.fileMap().get(file).getConfigData());
    }

    public Object get(SettingsTree.Item item) {
        Object changed = pending.get(item);
        if (changed != null) return changed;
        Object now = item.value().get();
        return now != null ? now : item.value().get();
    }

    public boolean any() {
        return !pending.isEmpty();
    }

    public void set(SettingsTree.Item item, Object value) {
        pending.put(item, value);
        apply();
    }

    public <T> void set(ForgeConfigSpec.ConfigValue<T> value, T changed) {
        all.stream().filter(item -> item.value() == value).findFirst().ifPresent(item -> set(item, changed));
    }

    public boolean save() {
        long start = System.nanoTime();
        while (!pending.isEmpty()) {
            try {
                write();
                pending.clear();
            } catch (IOException | ParsingException | WritingException e) {
                if (System.nanoTime() - start > BUSY_GIVE_UP_NANOS) {
                    DMZZero.LOG.warn("Couldn't save {} changed settings to {}: {}", pending.size(), config.get().getNioPath(), e.toString());
                    return false;
                }
                LockSupport.parkNanos(BUSY_PAUSE_NANOS);
            }
        }
        return true;
    }

    private void write() throws IOException {
        Path file = config.get().getNioPath().toRealPath();
        try (CommentedFileConfig copy = CommentedFileConfig.builder(file).preserveInsertionOrder().build()) {
            copy.load();
            for (SettingsTree.Item item : all) {
                if (copy.get(item.value().getPath()) == null) throw new IOException(item.path() + " is missing from the file");
            }
            pending.forEach((item, value) -> copy.set(item.value().getPath(), value));
            replaceFile(copy, file);
        }
        apply();
    }

    static void replaceFile(CommentedFileConfig copy, Path file) throws IOException {
        Path next = file.resolveSibling(file.getFileName() + ".new");
        try {
            copy.configFormat().createWriter().write(copy, next, WritingMode.REPLACE);
            Files.move(next, file, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(next);
        }
    }

    private void apply() {
        pending.forEach((item, value) -> replace(config.get(), item, value));
    }

    static void replace(Config live, SettingsTree.Item item, Object value) {
        List<String> path = item.value().getPath();
        Object section = live.get(path.subList(0, path.size() - 1));
        if (section instanceof Config c) c.valueMap().replace(path.get(path.size() - 1), value);
        item.value().clearCache();
    }
}

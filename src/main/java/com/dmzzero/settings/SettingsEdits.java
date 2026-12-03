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

// the settings screen's changes to one of the toml files. forge reloads a saved file on its own thread, emptying the
// config and filling it again, and ConfigValue.set in the middle of that makes the reload fail and loses the settings it
// hadn't read yet. so a change here only replaces a value that's there, and save doesn't write through forge's config
public final class SettingsEdits {
    private static final long PAUSE_NANOS = 1_000_000L;
    private static final long GIVE_UP_NANOS = 1_000_000_000L;

    private final Supplier<CommentedFileConfig> config;
    private final List<SettingsTree.Item> all;
    private final Map<SettingsTree.Item, Object> pending = new LinkedHashMap<>();

    SettingsEdits(ForgeConfigSpec spec, Supplier<CommentedFileConfig> config) {
        this.config = config;
        this.all = SettingsTree.of(spec);
    }

    /** Changes to the file Forge has loaded for this spec, by its name in {@link ConfigFiles}. */
    public static SettingsEdits of(ForgeConfigSpec spec, String file) {
        return new SettingsEdits(spec, () -> (CommentedFileConfig) ConfigTracker.INSTANCE.fileMap().get(file).getConfigData());
    }

    /** The setting as changed here, saved or not, or as it is. */
    public Object get(SettingsTree.Item item) {
        Object changed = pending.get(item);
        if (changed != null) return changed;
        // a reload emptying forge's cached value at that moment makes get return null
        Object now = item.value().get();
        return now != null ? now : item.value().get();
    }

    /** Whether anything changed here still has to be saved. */
    public boolean any() {
        return !pending.isEmpty();
    }

    /** Changes the setting in memory, so it counts at once. */
    public void set(SettingsTree.Item item, Object value) {
        pending.put(item, value);
        apply();
    }

    public <T> void set(ForgeConfigSpec.ConfigValue<T> value, T changed) {
        all.stream().filter(item -> item.value() == value).findFirst().ifPresent(item -> set(item, changed));
    }

    /** Writes the changes to the file. False when it can't be read whole or replaced: they count until the game closes. */
    public boolean save() {
        long start = System.nanoTime();
        while (!pending.isEmpty()) {
            try {
                write();
                pending.clear();
            } catch (IOException | ParsingException | WritingException e) {
                // a reload or a save has the file open, which takes a few milliseconds
                if (System.nanoTime() - start > GIVE_UP_NANOS) {
                    DMZZero.LOG.warn("Couldn't save {} changed settings to {}: {}", pending.size(), config.get().getNioPath(), e.toString());
                    return false;
                }
                LockSupport.parkNanos(PAUSE_NANOS);
            }
        }
        return true;
    }

    // a private copy of the file takes its place in one step, so a reload reads the whole old file or the whole new one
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

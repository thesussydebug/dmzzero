package com.dmzzero.settings;

import com.dmzzero.DMZZero;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public final class LineFile {
    private LineFile() {
    }

    public static boolean exists(String name) {
        return Files.exists(path(name));
    }

    public static List<String> read(String name) {
        Path file = path(name);
        if (!Files.exists(file)) return List.of();
        try {
            return Files.readAllLines(file);
        } catch (IOException e) {
            DMZZero.LOG.warn("Couldn't read {}", file, e);
            return List.of();
        }
    }

    public static void write(String name, Iterable<String> lines) {
        Path file = path(name);
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, lines);
        } catch (IOException e) {
            DMZZero.LOG.warn("Couldn't save {}", file, e);
        }
    }

    private static Path path(String name) {
        return FMLPaths.CONFIGDIR.get().resolve(name);
    }
}

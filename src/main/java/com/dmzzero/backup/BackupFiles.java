package com.dmzzero.backup;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

public final class BackupFiles {
    private static final String ENDING = ".nbt";

    private BackupFiles() {
    }

    static Path folder(Path root, UUID player) {
        return root.resolve(player.toString());
    }

    static synchronized void write(Path folder, long time, CompoundTag backup, int keep) throws IOException {
        Files.createDirectories(folder);
        Path temporary = folder.resolve(time + ".tmp");
        NbtIo.writeCompressed(backup, temporary.toFile());
        Files.move(temporary, folder.resolve(time + ENDING), StandardCopyOption.REPLACE_EXISTING);
        List<Long> all = times(folder);
        for (long old : all.subList(Math.min(keep, all.size()), all.size())) Files.deleteIfExists(folder.resolve(old + ENDING));
    }

    static synchronized List<Long> times(Path folder) throws IOException {
        List<Long> out = new ArrayList<>();
        if (!Files.isDirectory(folder)) return out;
        try (Stream<Path> files = Files.list(folder)) {
            files.map(f -> f.getFileName().toString()).filter(f -> f.matches("[0-9]{1,18}\\" + ENDING))
                    .forEach(f -> out.add(Long.parseLong(f.substring(0, f.length() - ENDING.length()))));
        }
        out.sort(Comparator.reverseOrder());
        return out;
    }

    static synchronized CompoundTag read(Path folder, long time) throws IOException {
        return NbtIo.readCompressed(folder.resolve(time + ENDING).toFile());
    }
}

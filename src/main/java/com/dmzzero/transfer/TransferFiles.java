package com.dmzzero.transfer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class TransferFiles {
    public static final String ENDING = ".nbt";
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_-]{1,96}\\.nbt");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss", Locale.ROOT);
    private static final int MOST_TRIES = 100;

    private TransferFiles() {
    }

    public static String name(String player, LocalDateTime time, String reason) {
        String safe = player.replaceAll("[^A-Za-z0-9_]", "_");
        return safe + "_" + STAMP.format(time) + (reason.isEmpty() ? "" : "_" + reason) + ENDING;
    }

    public static boolean valid(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    public static Path resolve(Path folder, String name) {
        if (!valid(name)) return null;
        Path file = folder.resolve(name).normalize();
        return folder.normalize().equals(file.getParent()) ? file : null;
    }

    public static String free(String name, int attempt) {
        if (attempt <= 1) return name;
        return name.substring(0, name.length() - ENDING.length()) + "-" + attempt + ENDING;
    }

    static synchronized String write(Path folder, String name, CompoundTag tag) throws IOException {
        Files.createDirectories(folder);
        String chosen = name;
        for (int attempt = 2; Files.exists(folder.resolve(chosen)); attempt++) {
            if (attempt > MOST_TRIES) throw new IOException("no free name for " + name);
            chosen = free(name, attempt);
        }
        Path temporary = folder.resolve(chosen + ".tmp");
        NbtIo.writeCompressed(tag, temporary.toFile());
        Files.move(temporary, folder.resolve(chosen), StandardCopyOption.REPLACE_EXISTING);
        return chosen;
    }

    static synchronized CompoundTag read(Path file) throws IOException {
        return NbtIo.readCompressed(file.toFile());
    }

    static synchronized List<String> names(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) return List.of();
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(f -> valid(f.getFileName().toString()))
                    .sorted(Comparator.comparingLong(TransferFiles::modified).reversed())
                    .map(f -> f.getFileName().toString()).toList();
        }
    }

    private static long modified(Path file) {
        try {
            return Files.getLastModifiedTime(file).toMillis();
        } catch (IOException e) {
            return 0;
        }
    }
}

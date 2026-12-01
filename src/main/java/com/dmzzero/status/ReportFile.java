package com.dmzzero.status;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class ReportFile {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss");

    private ReportFile() {
    }

    public static String name(LocalDateTime time) {
        return "dmzzero-debug-report-" + TIME.format(time) + ".json";
    }

    public static Path write(Path gameFolder, LocalDateTime time, JsonObject report) throws IOException {
        Path file = gameFolder.resolve("debug").resolve(name(time));
        Files.createDirectories(file.getParent());
        return Files.writeString(file, GSON.toJson(report) + "\n");
    }

    public static String shown(Path gameFolder, Path file, boolean full) {
        return full ? file.toString() : gameFolder.relativize(file).toString().replace('\\', '/');
    }
}

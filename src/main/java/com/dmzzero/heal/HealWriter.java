package com.dmzzero.heal;

import com.dmzzero.DMZZero;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class HealWriter {
    private static final long STOP_WAIT_SECONDS = 60;
    private static final String VANILLA_DATA_KEY = "data";
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "DMZ Zero healing save");
        t.setDaemon(true);
        return t;
    });

    private HealWriter() {
    }

    static void write(File file, Supplier<CompoundTag> data) {
        WRITER.execute(() -> writeViaTempFile(file, data));
    }

    private static void writeViaTempFile(File file, Supplier<CompoundTag> data) {
        Path target = file.toPath(), tmp = target.resolveSibling(target.getFileName() + ".tmp");
        try {
            CompoundTag root = new CompoundTag();
            root.put(VANILLA_DATA_KEY, data.get());
            NbtUtils.addCurrentDataVersion(root);
            NbtIo.writeCompressed(root, tmp.toFile());
            moveOverOldFile(tmp, target);
        } catch (IOException | RuntimeException e) {
            DMZZero.LOG.error("Could not save the healing list to {}", file, e);
        }
    }

    private static void moveOverOldFile(Path tmp, Path target) throws IOException {
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static boolean flush() {
        try {
            WRITER.submit(() -> {
            }).get(STOP_WAIT_SECONDS, TimeUnit.SECONDS);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            DMZZero.LOG.warn("The healing list was still being saved after {} s", STOP_WAIT_SECONDS, e);
            return false;
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        flush();
    }
}

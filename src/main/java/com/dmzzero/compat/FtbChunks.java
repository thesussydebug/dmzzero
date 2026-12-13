package com.dmzzero.compat;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class FtbChunks {
    static final String MOD_ID = "ftbchunks";
    private static final boolean INSTALLED = ModList.get().isLoaded(MOD_ID);
    private static volatile boolean broken;
    private static volatile boolean pvpBroken;

    private FtbChunks() {
    }

    public static boolean installed() {
        return INSTALLED && !broken;
    }

    public static String state() {
        if (!INSTALLED) return "absent";
        if (broken) return "broken";
        if (!ZeroConfig.SERVER.ftbClaims.get()) return "off";
        return pvpBroken ? "pvpBroken" : "on";
    }

    public static boolean refuses(ServerPlayer player, BlockPos pos) {
        return ask(() -> FtbClaims.refuses(player, pos), FtbChunks::broke);
    }

    public static boolean refusesEntity(ServerPlayer player, Entity target) {
        return ask(() -> FtbClaims.refusesEntity(player, target), FtbChunks::broke);
    }

    public static boolean blocksPvp(ServerPlayer attacker, Player victim) {
        return !pvpBroken && ask(() -> FtbPvp.blocks(attacker, victim), FtbChunks::pvpBroke);
    }

    private static boolean ask(BooleanSupplier question, Consumer<Throwable> failed) {
        if (!installed()) return false;
        try {
            return question.getAsBoolean();
        } catch (LinkageError | RuntimeException e) {
            failed.accept(e);
            return false;
        }
    }

    private static void broke(Throwable e) {
        if (broken) return;
        broken = true;
        DMZZero.LOG.warn("[DMZ Zero] FTB Chunks' claim API didn't answer as expected, so DMZ Zero no longer asks it about claims", e);
    }

    private static void pvpBroke(Throwable e) {
        if (pvpBroken) return;
        pvpBroken = true;
        DMZZero.LOG.warn("[DMZ Zero] FTB Chunks' PvP settings couldn't be read, so Glind spells, transformation bursts and giant stomps no longer follow its PvP rule in claims", e);
    }
}

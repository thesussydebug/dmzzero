package com.dmzzero.punch;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.punch.PunchChampionMath.Champion;
import com.dragonminez.common.init.entities.PunchMachineEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class PunchChampion {
    private static DamageSource pending;
    private static boolean testOff;

    private PunchChampion() {
    }

    public static void expect(DamageSource source) {
        pending = source;
    }

    public static void onHit(PunchMachineEntity machine, Player p, float damage) {
        if (!(p instanceof ServerPlayer player) || !enabled()) return;
        DamageSource source = pending != null && pending.getEntity() == player ? pending : null;
        take(player, damage, PunchTechniques.of(source, player));
    }

    static boolean take(ServerPlayer player, double damage, PunchTechniques.Hit hit) {
        PunchChampionSave save = PunchChampionSave.get(player.server);
        if (!PunchChampionMath.beats(save.champion(), damage)) return false;
        save.set(new Champion(damage, player.getUUID(), PunchChampionMath.name(player.getGameProfile().getName()), hit.technique(), hit.type()));
        return true;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !enabled()) return;
        PunchChampionSave save = PunchChampionSave.get(player.server);
        String name = player.getGameProfile().getName();
        Champion folded = PunchChampionMath.foldIn(save.champion(), player.getUUID(), name, PunchRecords.best(player));
        save.set(PunchChampionMath.renamed(folded, player.getUUID(), name));
    }

    public static boolean enabled() {
        return !testOff && ZeroConfig.SERVER.punchChampion.get();
    }

    public static void setTestOff(boolean off) {
        testOff = off;
    }

    public static Champion champion(MinecraftServer server) {
        return PunchChampionSave.get(server).champion();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        pending = null;
    }
}

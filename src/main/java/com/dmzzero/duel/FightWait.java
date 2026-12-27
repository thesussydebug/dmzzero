package com.dmzzero.duel;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.kishare.TossMath;
import com.dmzzero.realm.Battles;
import com.dmzzero.rival.Rivals;
import net.minecraft.SharedConstants;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class FightWait {
    private static final TossMath.Cooldowns ANY = new TossMath.Cooldowns();
    private static final TossMath.Cooldowns PLAYERS = new TossMath.Cooldowns();

    private FightWait() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity hurt = event.getEntity();
        Entity by = attacker(event.getSource());
        if (hurt.level().isClientSide() || by == null || by == hurt || !(event.getAmount() > 0)) return;
        boolean betweenPlayers = hurt instanceof ServerPlayer a && by instanceof ServerPlayer b && !Battles.sameLobby(a, b);
        if (hurt instanceof ServerPlayer player) start(player, betweenPlayers);
        if (by instanceof ServerPlayer player) start(player, betweenPlayers);
    }

    private static Entity attacker(DamageSource source) {
        ServerPlayer player = Rivals.attacker(source);
        if (player != null) return player;
        return source.getEntity() != null ? source.getEntity() : source.getDirectEntity();
    }

    private static void start(ServerPlayer player, boolean betweenPlayers) {
        int ticks = ZeroConfig.SERVER.fightWaitSeconds.get() * SharedConstants.TICKS_PER_SECOND;
        if (ticks <= 0 || Duels.inDuel(player) || Battles.involved(player)) return;
        long now = player.server.getTickCount();
        ANY.start(player.getUUID(), now, ticks);
        if (betweenPlayers) PLAYERS.start(player.getUUID(), now, ticks);
    }

    public static long left(ServerPlayer player) {
        return ANY.remaining(player.getUUID(), player.server.getTickCount());
    }

    public static boolean withPlayers(ServerPlayer player) {
        return PLAYERS.remaining(player.getUUID(), player.server.getTickCount()) > 0;
    }

    public static void clear() {
        ANY.clear();
        PLAYERS.clear();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        clear();
    }
}

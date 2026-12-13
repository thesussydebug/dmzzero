package com.dmzzero.tail;

import com.dmzzero.DMZZero;
import com.dmzzero.Hits;
import com.dmzzero.ZeroConfig;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.RaceCharacterConfig;
import com.dragonminez.common.events.DMZEvent;
import com.dragonminez.common.init.MainSounds;
import com.dragonminez.common.init.entities.ki.KiDiskEntity;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.AppearanceSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.server.storage.StorageManager;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Tails {
    private static final String ROOT = "dmzzero";
    private static final String KEY = "tailBack";
    private static final int CHECK_TICKS = 20;
    private static final Map<UUID, Long> DUE = new HashMap<>();
    private static final Set<UUID> DISC_HITS = new HashSet<>();
    private static final int COST = TickCost.id("fighting.tails", DUE::size);
    private static Boolean testCut;
    private static Boolean testRegrow;

    private Tails() {
    }

    public static void setTest(Boolean cut, Boolean regrow) {
        testCut = cut;
        testRegrow = regrow;
    }

    private static boolean cutOn() {
        return testCut != null ? testCut : ZeroConfig.SERVER.tailCut.get();
    }

    private static boolean regrowOn() {
        return testRegrow != null ? testRegrow : ZeroConfig.SERVER.tailRegrow.get();
    }

    @SubscribeEvent
    public static void onMitigated(DMZEvent.PlayerDamageMitigatedEvent event) {
        if (!cutOn()) return;
        ServerPlayer victim = event.getVictim();
        LivingEntity attacker = attacker(victim, event.getSource(), event.getFinalDamage());
        if (attacker != null) struck(victim, attacker, victim.getRandom().nextDouble());
    }

    public static LivingEntity attacker(ServerPlayer victim, DamageSource source, double finalDamage) {
        if (finalDamage <= 0 || !Hits.melee(source)) return null;
        return source.getEntity() instanceof LivingEntity a && source.getDirectEntity() == a && a != victim ? a : null;
    }

    public static boolean struck(ServerPlayer victim, LivingEntity attacker, double roll) {
        if (!cutOn()) return false;
        StatsData data = stats(victim);
        if (data == null || !data.getCharacter().isHasSaiyanTail() || !canHaveTail(data) || !data.getStatus().isTailVisible()) return false;
        if (!TailMath.behind(victim.getYRot(), attacker.getX() - victim.getX(), attacker.getZ() - victim.getZ())) return false;
        if (roll >= ZeroConfig.SERVER.tailCutChance.get()) return false;
        data.getCharacter().setHasSaiyanTail(false);
        NetworkHandler.sendToTrackingEntityAndSelf(new AppearanceSyncS2C(victim), victim);
        victim.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(), MainSounds.KATANA_SLASH.get(), SoundSource.PLAYERS, 1f, 1f);
        if (!lost(victim)) victim.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.tail.cut", "Your tail was cut off.")
                .withStyle(ChatFormatting.GRAY));
        return true;
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getSource().getDirectEntity() instanceof KiDiskEntity) || !regrowOn()) return;
        StatsData data = stats(player);
        if (data != null && data.getCharacter().isHasSaiyanTail()) DISC_HITS.add(player.getUUID());
    }

    public static boolean lost(ServerPlayer player) {
        if (!regrowOn()) return false;
        double days = ZeroConfig.SERVER.tailRegrowDays.get();
        long due = TailMath.dueAt(now(player.server), days);
        setDue(player, due);
        player.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.tail.cutBack", "Your tail was cut off. It grows back in %s days.",
                TailMath.days(days)).withStyle(ChatFormatting.GRAY));
        return true;
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || DISC_HITS.isEmpty() && DUE.isEmpty()) return;
        long start = TickCost.start();
        MinecraftServer server = event.getServer();
        if (!DISC_HITS.isEmpty()) afterDiscs(server);
        if (!DUE.isEmpty() && server.getTickCount() % CHECK_TICKS == 0) regrow(server);
        TickCost.add(COST, start);
    }

    private static void afterDiscs(MinecraftServer server) {
        for (UUID id : DISC_HITS) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) afterDisc(player);
        }
        DISC_HITS.clear();
    }

    public static void afterDisc(ServerPlayer player) {
        StatsData data = stats(player);
        if (data != null && !data.getCharacter().isHasSaiyanTail() && canHaveTail(data) && due(player) == 0L) lost(player);
    }

    private static void regrow(MinecraftServer server) {
        long now = now(server);
        for (Iterator<Map.Entry<UUID, Long>> it = DUE.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Long> e = it.next();
            ServerPlayer player = server.getPlayerList().getPlayer(e.getKey());
            if (player == null || settled(player, e.getValue(), now)) it.remove();
        }
    }

    public static boolean settled(ServerPlayer player, long due, long now) {
        StatsData data = stats(player);
        if (data == null) return true;
        if (StorageManager.isLoadPending(player) || !data.getStatus().isHasCreatedCharacter()) return false;
        boolean back = data.getCharacter().isHasSaiyanTail(), can = canHaveTail(data);
        if (!back && can && (now < due || !regrowOn())) return false;
        if (!back && can) grow(player, data);
        save(player, 0L);
        return true;
    }

    private static void grow(ServerPlayer player, StatsData data) {
        data.getCharacter().setHasSaiyanTail(true);
        NetworkHandler.sendToTrackingEntityAndSelf(new AppearanceSyncS2C(player), player);
        player.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.tail.back", "Your tail has grown back.")
                .withStyle(ChatFormatting.GOLD));
    }

    public static boolean canHaveTail(StatsData data) {
        String race = data.getCharacter().getRaceName();
        if ("saiyan".equalsIgnoreCase(race)) return true;
        RaceCharacterConfig config = ConfigManager.getRaceCharacter(race);
        return config != null && Boolean.TRUE.equals(config.getHasSaiyanTail());
    }

    public static long due(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getLong(KEY);
    }

    public static void setDue(Player player, long due) {
        save(player, due);
        if (due > 0L) DUE.put(player.getUUID(), due);
        else DUE.remove(player.getUUID());
    }

    private static void save(Player player, long due) {
        CompoundTag data = player.getPersistentData();
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag ours = persisted.getCompound(ROOT);
        if (due > 0L) ours.putLong(KEY, due);
        else ours.remove(KEY);
        persisted.put(ROOT, ours);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    private static long now(MinecraftServer server) {
        return server.overworld().getGameTime();
    }

    private static StatsData stats(Player player) {
        return StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        refresh(event.getEntity());
    }

    public static void refresh(Player player) {
        long due = due(player);
        if (due > 0L) DUE.put(player.getUUID(), due);
        else DUE.remove(player.getUUID());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        DUE.remove(event.getEntity().getUUID());
        DISC_HITS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        DUE.clear();
        DISC_HITS.clear();
        testCut = null;
        testRegrow = null;
    }
}

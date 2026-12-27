package com.dmzzero.moon;

import com.dmzzero.DMZZero;
import com.dmzzero.Spots;
import com.dmzzero.ZeroConfig;
import com.dmzzero.mixin.KiBlastAccess;
import com.dmzzero.scouter.ScouterMath;
import com.dmzzero.sense.CreaturePower;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.events.DMZEvent;
import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class FakeMoons {
    static final int RANGE = 200;
    private static final int MAX_LIFE = 99999;
    private static final String KEY = "dmzzero.fakeMoon";
    private static final String ROOT = "dmzzero";
    private static final String MADE = "fakeMoonOozaru";
    private static final int GONE_LIMIT = 1024;
    private static final Map<UUID, KiBlastEntity> LOADED = new HashMap<>();
    private static final Map<UUID, Made> APES = new HashMap<>();
    private static final FakeMoonMath.Recent GONE = new FakeMoonMath.Recent(GONE_LIMIT);
    private static Boolean testAnyone;
    private static final int COST = TickCost.id("world.fakeMoon", () -> LOADED.size() + APES.size());

    record Made(UUID moon, boolean lasts) {
    }

    record Aim(KiBlastEntity moon, Vec3 at) {
    }

    private FakeMoons() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof KiBlastEntity moon)) return;
        if (event.loadedFromDisk()) {
            if (data(moon).getBoolean("lasts") && !reloaded(moon)) event.setCanceled(true);
            return;
        }
        if (moon.getKiRenderType() == KiBlastEntity.RENDER_FAKE_MOON && !moon.getPersistentData().contains(KEY)) summoned(moon);
    }

    private static void summoned(KiBlastEntity moon) {
        Entity owner = moon.getOwner();
        CompoundTag tag = new CompoundTag();
        tag.putDouble("power", owner instanceof LivingEntity l ? CreaturePower.of(l) : 0);
        boolean lasts = owner instanceof ServerPlayer && ZeroConfig.SERVER.fakeMoonLasts.get();
        if (lasts) {
            tag.putBoolean("lasts", true);
            tag.putUUID("summoner", owner.getUUID());
            tag.putLong("at", owner.getServer().overworld().getGameTime());
        }
        moon.getPersistentData().put(KEY, tag);
        if (!lasts) return;
        LOADED.put(moon.getUUID(), moon);
        UUID old = FakeMoonSave.get(owner.getServer()).put(owner.getUUID(), moon.getUUID());
        if (old != null && !old.equals(moon.getUUID())) discard(owner.getServer(), old);
    }

    private static void discard(MinecraftServer server, UUID moon) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity e = level.getEntity(moon);
            if (e != null) {
                e.discard();
                return;
            }
        }
    }

    private static boolean reloaded(KiBlastEntity moon) {
        CompoundTag tag = data(moon);
        MinecraftServer server = moon.getServer();
        if (server == null || !tag.hasUUID("summoner")) return false;
        UUID summoner = tag.getUUID("summoner");
        FakeMoonSave save = FakeMoonSave.get(server);
        if (!moon.getUUID().equals(save.current(summoner))) return false;
        if (!ZeroConfig.SERVER.fakeMoonLasts.get() || !present(moon) && !staysAlone(moon, server)) {
            save.remove(summoner, moon.getUUID());
            GONE.add(moon.getUUID());
            return false;
        }
        restore(moon);
        LOADED.put(moon.getUUID(), moon);
        return true;
    }

    private static void restore(KiBlastEntity moon) {
        moon.setKiRenderType(KiBlastEntity.RENDER_FAKE_MOON);
        moon.setMaxLife(MAX_LIFE);
        moon.setParked(true);
        KiBlastAccess access = (KiBlastAccess) moon;
        access.dmzzero$setStartY(moon.getY());
        access.dmzzero$setFrozenTick(0);
    }

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof KiBlastEntity moon)) return;
        if (moon.getKiRenderType() != KiBlastEntity.RENDER_FAKE_MOON) return;
        LOADED.remove(moon.getUUID());
        Entity.RemovalReason why = moon.getRemovalReason();
        if (why == null || !why.shouldDestroy()) return;
        CompoundTag tag = data(moon);
        boolean lasts = tag.getBoolean("lasts");
        if (lasts && tag.hasUUID("summoner") && moon.getServer() != null) {
            FakeMoonSave.get(moon.getServer()).remove(tag.getUUID("summoner"), moon.getUUID());
        }
        if (lasts || tag.getBoolean("destroyed")) GONE.add(moon.getUUID());
    }

    public static boolean lasting(KiBlastEntity moon) {
        return !moon.level().isClientSide() && ZeroConfig.SERVER.fakeMoonLasts.get() && data(moon).getBoolean("lasts");
    }

    public static boolean held(KiBlastEntity moon) {
        if (moon.level().isClientSide() || moon.getKiRenderType() != KiBlastEntity.RENDER_FAKE_MOON || !lasting(moon)) return false;
        return ZeroConfig.SERVER.fakeMoonSummonerGone.get() != SummonerGone.GOES && !present(moon);
    }

    static boolean present(KiBlastEntity moon) {
        Entity owner = moon.getOwner();
        return owner != null && owner.level() == moon.level();
    }

    private static boolean staysAlone(KiBlastEntity moon, MinecraftServer server) {
        return FakeMoonMath.stays(ZeroConfig.SERVER.fakeMoonSummonerGone.get(), server.overworld().getGameTime(),
                data(moon).getLong("at"), ZeroConfig.SERVER.fakeMoonTimerMinutes.get());
    }

    static double power(KiBlastEntity moon) {
        return data(moon).getDouble("power");
    }

    private static CompoundTag data(KiBlastEntity moon) {
        return moon.getPersistentData().getCompound(KEY);
    }

    public static void setTestAnyone(Boolean on) {
        testAnyone = on;
    }

    private static boolean anyone() {
        return testAnyone != null ? testAnyone : ZeroConfig.SERVER.fakeMoonAnyone.get();
    }

    public static boolean hit(ServerPlayer p) {
        if (!ZeroConfig.SERVER.fakeMoonDestroyable.get()) return false;
        Aim aim = aimedAt(p);
        if (aim == null || !clear(p, aim.at())) return false;
        int percent = ZeroConfig.SERVER.fakeMoonBreakPower.get();
        if (anyone() || FakeMoonMath.breaks(CreaturePower.of(p), power(aim.moon()), percent)) {
            destroy(aim.moon(), p);
            return true;
        }
        String needed = ScouterMath.reading(FakeMoonMath.needed(power(aim.moon()), percent));
        p.displayClientMessage(Component.translatableWithFallback("dmzzero.fakeMoon.requires",
                "This fake moon requires %s battle power to destroy!", needed).withStyle(ChatFormatting.GRAY), true);
        return true;
    }

    static Aim aimedAt(Player p) {
        Vec3 eye = p.getEyePosition(), reach = p.getLookAngle().normalize().scale(RANGE), end = eye.add(reach);
        AABB box = p.getBoundingBox().expandTowards(reach).inflate(3);
        Aim best = null;
        for (KiBlastEntity moon : p.level().getEntitiesOfClass(KiBlastEntity.class, box, m -> live(m) && m.isParked())) {
            Optional<Vec3> at = moon.getBoundingBox().inflate(2).clip(eye, end);
            if (at.isPresent() && (best == null || eye.distanceToSqr(at.get()) < eye.distanceToSqr(best.at()))) best = new Aim(moon, at.get());
        }
        return best;
    }

    private static boolean clear(Player p, Vec3 to) {
        Vec3 eye = p.getEyePosition();
        List<int[]> chunks = FakeMoonMath.chunksOnLine(eye.x, eye.z, to.x, to.z);
        if (chunks.isEmpty()) return false;
        for (int[] chunk : chunks) {
            if (!p.level().hasChunk(chunk[0], chunk[1])) return false;
        }
        return Spots.clear(p, eye, to);
    }

    private static void destroy(KiBlastEntity moon, ServerPlayer by) {
        CompoundTag tag = data(moon);
        tag.putBoolean("destroyed", true);
        moon.getPersistentData().put(KEY, tag);
        ServerLevel level = (ServerLevel) moon.level();
        Component told = Component.translatableWithFallback("dmzzero.fakeMoon.destroyed", "%s destroyed a Fake Moon!",
                by.getGameProfile().getName()).withStyle(ChatFormatting.GOLD);
        for (ServerPlayer pl : level.players()) {
            if (pl.distanceToSqr(moon) > (double) RANGE * RANGE) continue;
            pl.sendSystemMessage(told);
            level.sendParticles(pl, ParticleTypes.EXPLOSION_EMITTER, true, moon.getX(), moon.getY(), moon.getZ(), 1, 0, 0, 0, 0);
        }
        level.playSound(null, moon.getX(), moon.getY(), moon.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 4f, 0.6f);
        moon.discard();
    }

    public static KiBlastEntity nearest(Player p) {
        KiBlastEntity best = null;
        for (KiBlastEntity moon : p.level().getEntitiesOfClass(KiBlastEntity.class, p.getBoundingBox().inflate(RANGE), FakeMoons::live)) {
            if (best == null || moon.distanceToSqr(p) < best.distanceToSqr(p)) best = moon;
        }
        return best;
    }

    private static boolean live(KiBlastEntity e) {
        return e.getKiRenderType() == KiBlastEntity.RENDER_FAKE_MOON && !e.isRemoved();
    }

    @SubscribeEvent
    public static void onFormChange(DMZEvent.FormChangeEvent event) {
        ServerPlayer p = event.getPlayer();
        if (!MoonMath.oozaru(event.getNewForm())) {
            untag(p);
            return;
        }
        if (MoonMath.oozaru(event.getOldForm()) || MoonLook.byMoon(p)) return;
        Aim aim = aimedAt(p);
        KiBlastEntity moon = aim != null ? aim.moon() : nearest(p);
        if (moon != null) tag(p, moon);
    }

    public static UUID madeBy(ServerPlayer p) {
        Made made = APES.get(p.getUUID());
        return made == null ? null : made.moon();
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.getServer().getTickCount() % 20 != 0) return;
        long start = TickCost.start();
        tick(event.getServer());
        TickCost.add(COST, start);
    }

    public static void tick(MinecraftServer server) {
        if (!LOADED.isEmpty() && ZeroConfig.SERVER.fakeMoonLasts.get()) checkSummoners(server);
        if (!APES.isEmpty()) {
            for (UUID id : List.copyOf(APES.keySet())) {
                ServerPlayer p = server.getPlayerList().getPlayer(id);
                if (p != null) check(p);
            }
        }
    }

    private static void checkSummoners(MinecraftServer server) {
        for (KiBlastEntity moon : List.copyOf(LOADED.values())) {
            if (!moon.isRemoved() && !present(moon) && !staysAlone(moon, server)) moon.discard();
        }
    }

    public static boolean check(ServerPlayer p) {
        Made made = APES.get(p.getUUID());
        if (made == null) return false;
        boolean gone = GONE.contains(made.moon()) || made.lasts() && !FakeMoonSave.get(p.server).holds(made.moon());
        return gone && revert(p);
    }

    private static boolean revert(ServerPlayer p) {
        KiBlastEntity other = nearest(p);
        if (other != null) {
            tag(p, other);
            return false;
        }
        untag(p);
        return ZeroConfig.SERVER.fakeMoonRevertsOozaru.get() && Moon.shrinkBack(p,
                Component.translatableWithFallback("dmzzero.fakeMoon.shrink", "The Fake Moon is gone, and you shrink back to normal."));
    }

    static boolean holds(ServerPlayer p) {
        Made made = APES.get(p.getUUID());
        if (made == null || !ZeroConfig.SERVER.fakeMoonDestroyable.get() || !ZeroConfig.SERVER.fakeMoonRevertsOozaru.get()) return false;
        if (made.lasts()) return FakeMoonSave.get(p.server).holds(made.moon());
        return p.serverLevel().getEntity(made.moon()) instanceof KiBlastEntity moon && live(moon);
    }

    static void tag(ServerPlayer p, KiBlastEntity moon) {
        Made made = new Made(moon.getUUID(), data(moon).getBoolean("lasts"));
        APES.put(p.getUUID(), made);
        CompoundTag tag = new CompoundTag();
        tag.putUUID("moon", made.moon());
        tag.putBoolean("lasts", made.lasts());
        write(p, tag);
    }

    private static void untag(ServerPlayer p) {
        if (APES.remove(p.getUUID()) != null) write(p, null);
    }

    private static void write(ServerPlayer p, CompoundTag tag) {
        CompoundTag persisted = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = persisted.getCompound(ROOT);
        if (tag != null) root.put(MADE, tag);
        else root.remove(MADE);
        persisted.put(ROOT, root);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    static boolean keeps(ServerPlayer p) {
        Made made = saved(p);
        return made != null && made.lasts() && FakeMoonSave.get(p.server).holds(made.moon());
    }

    private static Made saved(ServerPlayer p) {
        CompoundTag tag = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getCompound(MADE);
        return tag.hasUUID("moon") ? new Made(tag.getUUID("moon"), tag.getBoolean("lasts")) : null;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        Made made = saved(p);
        if (made != null) APES.put(p.getUUID(), made);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        APES.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        LOADED.clear();
        APES.clear();
        GONE.clear();
    }
}

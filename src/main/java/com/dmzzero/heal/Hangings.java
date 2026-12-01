package com.dmzzero.heal;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.realm.NullRealm;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.init.entities.ki.AbstractKiProjectile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.function.Function;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Hangings {
    private static final int COST = TickCost.id("world.healing");
    private static final TagKey<EntityType<?>> KEPT =
            TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(DMZZero.MOD_ID, "rehung"));
    public static final int MAX_PER_DIMENSION = 500;
    private static final int CHECK_TICKS = 20;
    private static final int PER_CHECK = 32;
    private static final int UNLOADED_RETRY = 600;

    private Hangings() {
    }

    public static boolean keep(HangingEntity hung) {
        if (!(hung.level() instanceof ServerLevel level) || !keeps(level, hung)) return false;
        long[] walls = walls(hung);
        long due = latestDue(HealSave.get(level).queue(), walls);
        return due != Long.MIN_VALUE && store(level, hung, walls, due);
    }

    public static boolean keepBlasted(HangingEntity hung, DamageSource source) {
        if (!(source.getDirectEntity() instanceof AbstractKiProjectile) || !ZeroConfig.SERVER.healKiBlasts.get()) return false;
        if (!(hung.level() instanceof ServerLevel level) || !keeps(level, hung)) return false;
        return store(level, hung, walls(hung), HealMath.due(level.getGameTime(), ZeroConfig.SERVER.healMinutes.get()));
    }

    private static boolean keeps(ServerLevel level, HangingEntity hung) {
        return ZeroConfig.SERVER.healing.get() && hung.getType().is(KEPT)
                && !level.dimension().equals(NullRealm.KEY)
                && HangingSave.get(level).size() < MAX_PER_DIMENSION;
    }

    private static long[] walls(HangingEntity hung) {
        AABB box = hung.getBoundingBox().deflate(0.01);
        Direction behind = hung.getDirection().getOpposite();
        return BlockPos.betweenClosedStream(box).mapToLong(p -> p.relative(behind).asLong()).toArray();
    }

    private static long latestDue(HealQueue q, long[] walls) {
        long latest = Long.MIN_VALUE;
        for (long wall : walls) if (q.pending(wall)) latest = Math.max(latest, q.dueOf(wall));
        return latest;
    }

    private static boolean store(ServerLevel level, HangingEntity hung, long[] walls, long due) {
        CompoundTag tag = new CompoundTag();
        if (!hung.save(tag)) return false;
        HangingSave.get(level).add(new HangingSave.Hung(tag, hung.getPos().immutable(), walls, due, true));
        hung.kill();
        tellComparators(level, hung);
        return true;
    }

    private static void tellComparators(ServerLevel level, HangingEntity hung) {
        level.updateNeighbourForOutputSignal(hung.getPos(), Blocks.AIR);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() || !(event.getEntity() instanceof HangingEntity hung)) return;
        if (event.getLevel() instanceof ServerLevel level) HangingSave.get(level).forget(hung.getUUID());
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.getGameTime() % CHECK_TICKS != 0) return;
        long start = TickCost.start();
        check(level);
        TickCost.add(COST, start);
    }

    public static void check(ServerLevel level) {
        tick(level, level.getGameTime());
        HangingSave.get(level).saveNow(level);
    }

    public static int tick(ServerLevel level, long now) {
        HangingSave save = HangingSave.get(level);
        if (save.size() == 0) return 0;
        int back = 0, looked = 0;
        for (HangingSave.Hung hung : save.waiting()) {
            if (hung.due() > now) continue;
            if (looked++ >= PER_CHECK) break;
            if (bring(level, save, hung, now)) back++;
        }
        return back;
    }

    private static boolean bring(ServerLevel level, HangingSave save, HangingSave.Hung hung, long now) {
        if (!loaded(level, hung)) {
            save.postpone(hung, now + UNLOADED_RETRY);
            return false;
        }
        long wallDue = latestDue(HealSave.get(level).queue(), hung.walls());
        if (hung.rehang() && ZeroConfig.SERVER.healing.get() && wallDue != Long.MIN_VALUE) {
            save.postpone(hung, Math.max(now + CHECK_TICKS, wallDue));
            return false;
        }
        Entity loaded = EntityType.loadEntityRecursive(hung.entity(), level, Function.identity());
        if (!save.remove(hung)) return false;
        if (!(loaded instanceof HangingEntity entity)) {
            DMZZero.LOG.warn("Could not bring back {} at {}", hung.entity().getString("id"), hung.at());
            return false;
        }
        if (level.getEntity(entity.getUUID()) != null) return false;
        if (!hung.rehang() || !entity.survives() || !level.addFreshEntity(entity)) {
            entity.dropItem(null);
            return false;
        }
        entity.playPlacementSound();
        tellComparators(level, entity);
        return true;
    }

    private static boolean loaded(ServerLevel level, HangingSave.Hung hung) {
        if (!level.isAreaLoaded(hung.at(), 1) || !level.areEntitiesLoaded(ChunkPos.asLong(hung.at()))) return false;
        for (long wall : hung.walls()) if (!level.isLoaded(BlockPos.of(wall))) return false;
        return true;
    }
}

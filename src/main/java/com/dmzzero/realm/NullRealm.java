package com.dmzzero.realm;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Comparator;

import static com.dmzzero.realm.BattleMath.inDisc;
import static com.dmzzero.realm.BattleMath.rim;
import static com.dmzzero.realm.BattleMath.slotX;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class NullRealm {
    private static final int COST = TickCost.id("versus.battles");
    public static final ResourceKey<Level> KEY = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(DMZZero.MOD_ID, "null_realm"));
    public static final int FLOOR_Y = 96;
    public static final int STAND_Y = FLOOR_Y + 1;
    private static final int THICKNESS = 4;
    private static final int HEADROOM = 6;
    private static final int STANDS_GAP = 12;
    private static final int STANDS_RADIUS = 6;
    private static final int STANDS_FLOOR = FLOOR_Y + 10;
    private static final int STANDS_CLEAR_HEIGHT = 4;
    private static final int BUILD_MARGIN = 2;
    private static final int GRIEFABLE_MARGIN = 2;
    private static final int ITEM_SWEEP_HEIGHT = 40;
    private static final int FALL_LIMIT = FLOOR_Y - 24;
    private static final int GUARD_EVERY_TICKS = 20;
    private static final String FLY_SKILL = "fly";
    private static final String ROOT = "dmzzero";
    private static final String RETURN = "realmReturn";
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState FLOOR = Blocks.SMOOTH_STONE.defaultBlockState();
    private static final BlockState RIM = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
    private static final BlockState BODY = Blocks.STONE_BRICKS.defaultBlockState();
    private static final BlockState STANDS = Blocks.POLISHED_ANDESITE.defaultBlockState();
    private static final BlockState RAIL = Blocks.GLASS.defaultBlockState();
    private static final int LONGEST_JOIN_SECONDS = 600;
    private static final int STAGE_TICKET_SECONDS = LONGEST_JOIN_SECONDS + 10;
    private static final int HOME_TICKET_SECONDS = 15;
    private static final TicketType<ChunkPos> STAGE_TICKET = TicketType.create("dmzzero_stage", Comparator.comparingLong(ChunkPos::toLong),
            SharedConstants.TICKS_PER_SECOND * STAGE_TICKET_SECONDS);
    private static final TicketType<ChunkPos> HOME_TICKET = TicketType.create("dmzzero_home", Comparator.comparingLong(ChunkPos::toLong),
            SharedConstants.TICKS_PER_SECOND * HOME_TICKET_SECONDS);
    private static final int HOME_REACH = 2;
    private static int sentHome;
    private static int lastBuilt;

    private NullRealm() {
    }

    public static ServerLevel level(MinecraftServer server) {
        return server.getLevel(KEY);
    }

    public static boolean in(Entity e) {
        return e.level().dimension().equals(KEY);
    }

    public static Vec3 center(int slot) {
        return new Vec3(slotX(slot) + 0.5, STAND_Y, 0.5);
    }

    public static Vec3 stands(int slot, int radius) {
        return new Vec3(slotX(slot) + 0.5, STANDS_FLOOR + 1, standsZ(radius) + 0.5);
    }

    private static int standsZ(int radius) {
        return -(radius + STANDS_GAP);
    }

    public static void preload(ServerLevel level, int slot, int radius) {
        ChunkPos at = stageChunk(slot);
        level.getChunkSource().addRegionTicket(STAGE_TICKET, at, BattleMath.chunkReach(slotX(slot), buildReach(radius)), at);
    }

    public static void release(ServerLevel level, int slot, int radius) {
        ChunkPos at = stageChunk(slot);
        level.getChunkSource().removeRegionTicket(STAGE_TICKET, at, BattleMath.chunkReach(slotX(slot), buildReach(radius)), at);
    }

    private static ChunkPos stageChunk(int slot) {
        return new ChunkPos(slotX(slot) >> 4, 0);
    }

    public static void preloadHome(ServerPlayer p) {
        CompoundTag t = persisted(p).getCompound(ROOT).getCompound(RETURN);
        if (t.isEmpty()) return;
        ServerLevel to = returnLevel(p.server, t);
        if (to == null || to.dimension().equals(KEY)) return;
        ChunkPos at = new ChunkPos(BlockPos.containing(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")));
        to.getChunkSource().addRegionTicket(HOME_TICKET, at, HOME_REACH, at);
    }

    private static int buildReach(int radius) {
        return radius + STANDS_GAP + STANDS_RADIUS + BUILD_MARGIN;
    }

    public static int build(ServerLevel level, int slot, int radius) {
        int cx = slotX(slot);
        int reach = buildReach(radius);
        loadChunksAround(level, cx, reach);
        int changed = buildStage(level, cx, radius) + buildStands(level, cx, radius);
        discardDroppedItems(level, cx, reach);
        lastBuilt = changed;
        return changed;
    }

    private static void loadChunksAround(ServerLevel level, int cx, int reach) {
        for (int x = (cx - reach) >> 4; x <= (cx + reach) >> 4; x++) {
            for (int z = (-reach) >> 4; z <= reach >> 4; z++) level.getChunk(x, z);
        }
    }

    private static int buildStage(ServerLevel level, int cx, int radius) {
        int changed = 0;
        for (int dx = -radius - 1; dx <= radius + 1; dx++) {
            for (int dz = -radius - 1; dz <= radius + 1; dz++) {
                boolean disc = inDisc(dx, dz, radius);
                boolean edge = rim(dx, dz, radius);
                for (int y = FLOOR_Y - THICKNESS + 1; y <= FLOOR_Y + HEADROOM; y++) {
                    changed += set(level, new BlockPos(cx + dx, y, dz), stageBlock(disc, edge, y));
                }
            }
        }
        return changed;
    }

    private static BlockState stageBlock(boolean disc, boolean edge, int y) {
        if (!disc || y > FLOOR_Y) return AIR;
        if (y == FLOOR_Y) return edge ? RIM : FLOOR;
        return BODY;
    }

    private static int buildStands(ServerLevel level, int cx, int radius) {
        int changed = 0;
        int sz = standsZ(radius);
        for (int dx = -STANDS_RADIUS - 1; dx <= STANDS_RADIUS + 1; dx++) {
            for (int dz = -STANDS_RADIUS - 1; dz <= STANDS_RADIUS + 1; dz++) {
                if (!inDisc(dx, dz, STANDS_RADIUS)) continue;
                boolean edge = rim(dx, dz, STANDS_RADIUS);
                changed += set(level, new BlockPos(cx + dx, STANDS_FLOOR, sz + dz), STANDS);
                changed += set(level, new BlockPos(cx + dx, STANDS_FLOOR + 1, sz + dz), edge ? RAIL : AIR);
                for (int y = STANDS_FLOOR + 2; y <= STANDS_FLOOR + STANDS_CLEAR_HEIGHT; y++) {
                    changed += set(level, new BlockPos(cx + dx, y, sz + dz), AIR);
                }
            }
        }
        return changed;
    }

    private static void discardDroppedItems(ServerLevel level, int cx, int reach) {
        AABB area = new AABB(cx - reach, FLOOR_Y - ITEM_SWEEP_HEIGHT, -reach, cx + reach, FLOOR_Y + ITEM_SWEEP_HEIGHT, reach);
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, area)) item.discard();
    }

    private static int set(ServerLevel level, BlockPos pos, BlockState want) {
        if (level.getBlockState(pos) == want) return 0;
        level.setBlock(pos, want, Block.UPDATE_CLIENTS);
        return 1;
    }

    public static boolean griefable(BlockPos pos) {
        int radius = ZeroConfig.SERVER.stageRadius.get();
        int slot = (int) Math.round(pos.getX() / (double) BattleMath.SLOT_SPACING);
        int dx = pos.getX() - slotX(slot);
        boolean stageHeight = pos.getY() <= FLOOR_Y + 2 && pos.getY() >= FLOOR_Y - THICKNESS - 1;
        return stageHeight && inDisc(dx, pos.getZ(), radius + GRIEFABLE_MARGIN);
    }

    public static boolean onStageBlock(ServerLevel level, int slot, int dx, int dz) {
        return level.getBlockState(new BlockPos(slotX(slot) + dx, FLOOR_Y, dz)).is(Blocks.SMOOTH_STONE);
    }

    public static void saveReturn(ServerPlayer p, boolean flying) {
        saveReturn(p, p, flying);
    }

    public static void saveReturn(ServerPlayer p, ServerPlayer at, boolean flying) {
        CompoundTag t = new CompoundTag();
        t.putString("dim", at.level().dimension().location().toString());
        t.putDouble("x", at.getX());
        t.putDouble("y", at.getY());
        t.putDouble("z", at.getZ());
        t.putFloat("yaw", at.getYRot());
        t.putFloat("pitch", at.getXRot());
        t.putBoolean("fly", flying);
        CompoundTag persisted = persisted(p);
        CompoundTag root = persisted.getCompound(ROOT);
        root.put(RETURN, t);
        persisted.put(ROOT, root);
        savePersisted(p, persisted);
    }

    public static boolean hasReturn(ServerPlayer p) {
        return hasReturn(persisted(p));
    }

    public static boolean hasReturn(CompoundTag persisted) {
        return persisted.getCompound(ROOT).contains(RETURN);
    }

    private static CompoundTag takeReturn(ServerPlayer p) {
        CompoundTag persisted = persisted(p);
        CompoundTag root = persisted.getCompound(ROOT);
        if (!root.contains(RETURN)) return null;
        CompoundTag t = root.getCompound(RETURN);
        root.remove(RETURN);
        persisted.put(ROOT, root);
        savePersisted(p, persisted);
        return t;
    }

    public static void clearReturn(ServerPlayer p) {
        takeReturn(p);
    }

    public static void sendHome(ServerPlayer p) {
        CompoundTag t = takeReturn(p);
        if (!p.isAlive()) return;
        ServerLevel to = t == null ? null : returnLevel(p.server, t);
        if (canReturnTo(to, p)) {
            place(p, to, t.getDouble("x"), t.getDouble("y"), t.getDouble("z"), t.getFloat("yaw"), t.getFloat("pitch"));
            if (t.getBoolean("fly")) setFlying(p, true);
        } else {
            sendToWorldSpawn(p);
        }
        p.fallDistance = 0;
        sentHome++;
    }

    private static boolean canReturnTo(ServerLevel to, ServerPlayer p) {
        boolean isFake = p instanceof FakePlayer;
        return to != null && (!to.dimension().equals(KEY) || isFake);
    }

    private static void sendToWorldSpawn(ServerPlayer p) {
        ServerLevel overworld = p.server.overworld();
        BlockPos spawn = overworld.getSharedSpawnPos();
        int y = overworld.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
        place(p, overworld, spawn.getX() + 0.5, y, spawn.getZ() + 0.5, p.getYRot(), 0f);
    }

    private static ServerLevel returnLevel(MinecraftServer server, CompoundTag t) {
        ResourceLocation id = ResourceLocation.tryParse(t.getString("dim"));
        return id == null ? null : server.getLevel(ResourceKey.create(Registries.DIMENSION, id));
    }

    public static void place(ServerPlayer p, ServerLevel level, double x, double y, double z, float yaw, float pitch) {
        if (p instanceof FakePlayer) {
            if (p.level() == level) p.moveTo(x, y, z, yaw, pitch);
            return;
        }
        p.teleportTo(level, x, y, z, yaw, pitch);
    }

    static void setFlying(ServerPlayer p, boolean flying) {
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, p).orElse(null);
        if (data == null || data.getSkills().isSkillActive(FLY_SKILL) == flying) return;
        data.getSkills().setSkillActive(FLY_SKILL, flying);
        if (p.connection != null) NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(p), p);
    }

    private static CompoundTag persisted(ServerPlayer p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    private static void savePersisted(ServerPlayer p, CompoundTag persisted) {
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        long start = TickCost.start();
        playerTick(event);
        TickCost.add(COST, start);
    }

    private static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || !in(p)) return;
        if (p.isCreative() || p.isSpectator() || !p.isAlive()) return;
        setFlying(p, false);
        if (p.tickCount % GUARD_EVERY_TICKS == 0) guard(p);
    }

    public static void guard(ServerPlayer p) {
        if (!Battles.involved(p)) {
            p.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.battle.realm_closed",
                    "The Null Realm only opens for a battle.").withStyle(ChatFormatting.GRAY));
            sendHome(p);
            return;
        }
        if (p.getY() < FALL_LIMIT) Battles.catchFall(p);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !in(p)) return;
        Battles.loggedBackIn(p);
        if (!Battles.involved(p) && !p.isCreative() && !p.isSpectator()) sendHome(p);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() == null || event.getPlayer().isCreative() || !(event.getLevel() instanceof Level level)) return;
        if (level.dimension().equals(KEY)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof Player p) || p.isCreative() || !(event.getLevel() instanceof Level level)) return;
        if (level.dimension().equals(KEY)) event.setCanceled(true);
    }

    public static int sentHome() {
        return sentHome;
    }

    public static int lastBuilt() {
        return lastBuilt;
    }
}

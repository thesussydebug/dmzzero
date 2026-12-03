package com.dmzzero.garden;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroRegistry;
import com.dmzzero.heal.HealSave;
import com.dmzzero.scouter.Scouters;
import com.dmzzero.status.TickCost;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

// korin grows the senzu, and yajirobe ate half his harvest. dmz's senzu bean planted in farmland grows a senzu bush
// (SenzuBushBlock) that gives beans every few in-game days; picking it or digging it up gives senzu
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class SenzuGarden {
    static final ResourceLocation SENZU = new ResourceLocation("dragonminez", "senzu_bean");
    static final ResourceLocation KORIN = new ResourceLocation("dragonminez", "master_karin");
    private static final int CHECK_TICKS = 20;
    private static final Set<ResourceKey<Level>> GROWING = new HashSet<>();
    private static final int COST = TickCost.id("world.senzuGarden", GROWING::size);

    private SenzuGarden() {
    }

    /** DMZ's senzu bean, or empty when DMZ doesn't have it. */
    public static ItemStack bean(int count) {
        Item item = ForgeRegistries.ITEMS.getValue(SENZU);
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, count);
    }

    public static boolean isBean(ItemStack stack) {
        return !stack.isEmpty() && SENZU.equals(ForgeRegistries.ITEMS.getKey(stack.getItem()));
    }

    // farmland only, so eating a senzu while looking at the ground doesn't plant it
    static boolean soil(BlockState state) {
        return state.is(Blocks.FARMLAND);
    }

    // a senzu bean or a Senzu Bush item
    private static boolean plantable(ItemStack stack) {
        return isBean(stack) || stack.is(ZeroRegistry.SENZU_BUSH_ITEM.get());
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!ZeroRegistry.registeredHere()) return;
        BlockPos pos = event.getPos();
        if (!(event.getLevel() instanceof ServerLevel level)) {
            // the client doesn't go on to eat the bean it's planting
            if (plantable(event.getItemStack()) && event.getFace() == Direction.UP && soil(event.getLevel().getBlockState(pos))
                    && event.getLevel().getBlockState(pos.above()).canBeReplaced() && ZeroConfig.read(ZeroConfig.SERVER.senzuGarden, false)) {
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.SUCCESS);
            }
            return;
        }
        if (!ZeroConfig.SERVER.senzuGarden.get() || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!plantable(event.getItemStack()) || event.getFace() != Direction.UP || !soil(level.getBlockState(pos))) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        plant(player, level, pos, event.getFace(), event.getItemStack());
    }

    /** Plants a bush from the held bean or Senzu Bush. Returns "planted" or why not: off, face, soil, blocked, too_many, full. */
    public static String plant(ServerPlayer player, ServerLevel level, BlockPos soil, Direction face, ItemStack stack) {
        if (!ZeroConfig.SERVER.senzuGarden.get()) return "off";
        if (face != Direction.UP) return "face";
        if (!soil(level.getBlockState(soil))) return "soil";
        BlockPos at = soil.above();
        SenzuSave save = SenzuSave.get(level);
        BlockState up = level.getBlockState(at);
        if (!up.canBeReplaced() || !up.getFluidState().isEmpty() || save.has(at.asLong()) || !player.mayUseItemAt(at, face, stack)) return "blocked";
        int max = ZeroConfig.SERVER.senzuBushes.get();
        if (owned(level.getServer(), player.getUUID()) >= max) {
            tell(player, "too_many", "You already have %s senzu bushes growing.", max);
            return "too_many";
        }
        if (save.size() >= SenzuSave.MAX) {
            tell(player, "full", "Too many senzu bushes are growing here already.");
            return "full";
        }
        BlockSnapshot snapshot = BlockSnapshot.create(level.dimension(), level, at);
        level.setBlock(at, bush(0), Block.UPDATE_ALL);
        // claim and protection mods answer the same place event a placed block gets
        if (ForgeEventFactory.onBlockPlace(player, snapshot, Direction.UP)) {
            snapshot.restore(true, false);
            return "blocked";
        }
        long now = level.getGameTime();
        boolean korin = nearKorin(level, at);
        SenzuSave.Bush bush = new SenzuSave.Bush(at.asLong(), player.getUUID(), now, false, korin);
        save.add(bush);
        GROWING.add(level.dimension());
        PlantGuard.mark(player);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        level.playSound(null, at, SoundEvents.SWEET_BERRY_BUSH_PLACE, SoundSource.BLOCKS, 1f, 0.8f);
        if (korin) tell(player, "planted_korin", "The senzu takes root near Korin. Its first bean is ready in %s in-game days.", days(bush));
        else tell(player, "planted", "The senzu takes root. Its first bean is ready in %s in-game days.", days(bush));
        return "planted";
    }

    /** Picks a ripe bush. Returns "picked" or why not: not_bush, not_ripe. */
    public static String harvest(ServerPlayer player, ServerLevel level, BlockPos pos) {
        SenzuSave save = SenzuSave.get(level);
        SenzuSave.Bush b = save.find(pos.asLong());
        if (b == null || !level.getBlockState(pos).is(ZeroRegistry.SENZU_BUSH.get())) return "not_bush";
        long now = level.getGameTime(), ripen = ripen(b);
        if (!SenzuMath.ripe(now, b.since(), ripen)) {
            tell(player, "not_ripe", "Not ripe yet: about %s more in-game hours.", SenzuMath.hoursLeft(now, b.since(), ripen));
            return "not_ripe";
        }
        Block.popResource(level, pos, bean(ZeroConfig.SERVER.senzuBeans.get()));
        save.picked(pos.asLong(), now);
        level.setBlock(pos, bush(1), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1f, 0.8f);
        return "picked";
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level) || level.getGameTime() % CHECK_TICKS != 0) return;
        if (!GROWING.contains(level.dimension()) || !ZeroConfig.SERVER.senzuGarden.get()) return;
        long start = TickCost.start();
        grow(level);
        TickCost.add(COST, start);
    }

    /** Once a second: each loaded bush shows its stage. A bush gone for good is forgotten; one healing will bring back waits. */
    public static int grow(ServerLevel level) {
        SenzuSave save = SenzuSave.get(level);
        if (save.size() == 0) {
            GROWING.remove(level.dimension());
            return 0;
        }
        long now = level.getGameTime();
        int changed = 0;
        for (SenzuSave.Bush b : save.all()) {
            long ripen = ripen(b);
            BlockPos pos = BlockPos.of(b.pos());
            BlockState s = level.isLoaded(pos) ? level.getBlockState(pos) : null;
            // a bush planted before 0.17.15 is still vanilla's sweet berry bush, and so is one healing puts back
            if (s != null && s.is(Blocks.SWEET_BERRY_BUSH)) {
                s = bush(s.getValue(SweetBerryBushBlock.AGE));
                setStage(level, pos, s);
            }
            if (s != null && !s.is(ZeroRegistry.SENZU_BUSH.get())) {
                if (!HealSave.get(level).queue().pending(b.pos())) save.forget(b.pos());
                continue;
            }
            // ripening is the clock's doing, so the owner hears of it wherever they are
            if (SenzuMath.justRipened(now, b.since(), ripen, CHECK_TICKS)) tellRipe(level, b);
            if (s == null) continue;
            int age = SenzuMath.age(now, b.since(), ripen, b.picked());
            if (s.getValue(SenzuBushBlock.AGE) == age) continue;
            setStage(level, pos, s.setValue(SenzuBushBlock.AGE, age));
            if (age == SenzuMath.RIPE) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.7, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0);
            changed++;
        }
        return changed;
    }

    private static void tellRipe(ServerLevel level, SenzuSave.Bush b) {
        if (!ZeroConfig.SERVER.senzuRipeNotice.get()) return;
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(b.owner());
        if (owner == null) return;
        owner.sendSystemMessage(Component.translatableWithFallback("message.dmzzero.senzu.ripe", "Your senzu bush at %s in %s is ripe.",
                GardenCommand.at(b.pos()), Scouters.worldName(level)).withStyle(ChatFormatting.GREEN));
    }

    // a planted bush a player dug up gives its bean back
    static void dugUp(ServerLevel level, BlockPos pos) {
        SenzuSave save = SenzuSave.get(level);
        if (!save.has(pos.asLong())) return;
        save.forget(pos.asLong());
        Block.popResource(level, pos, bean(1));
    }

    // a quiet change that still tells the comparators around it. a neighbour update would too, but it could pop the bush
    // and ripple on; this one only reaches comparators, and only in chunks that are loaded
    static void setStage(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        level.updateNeighbourForOutputSignal(pos, state.getBlock());
    }

    private static BlockState bush(int age) {
        return ZeroRegistry.SENZU_BUSH.get().defaultBlockState().setValue(SenzuBushBlock.AGE, age);
    }

    static int owned(MinecraftServer server, UUID owner) {
        int n = 0;
        for (ServerLevel l : server.getAllLevels()) n += SenzuSave.get(l).owned(owner);
        return n;
    }

    public static long ripen(SenzuSave.Bush b) {
        return SenzuMath.ripenTicks(ZeroConfig.SERVER.senzuRipenDays.get(), b.korin() ? ZeroConfig.SERVER.korinSpeed.get() : 1.0);
    }

    private static String days(SenzuSave.Bush b) {
        return SenzuMath.days(ripen(b));
    }

    // korin grows the senzu at his tower: dmz's own korin within korinRange when it's planted. one look, at planting
    public static boolean nearKorin(ServerLevel level, BlockPos at) {
        int range = ZeroConfig.SERVER.korinRange.get();
        if (range <= 0) return false;
        Vec3 center = Vec3.atCenterOf(at);
        return !level.getEntities((Entity) null, new AABB(at).inflate(range),
                e -> isKorin(e) && e.distanceToSqr(center) <= (double) range * range).isEmpty();
    }

    public static boolean isKorin(Entity e) {
        return KORIN.equals(ForgeRegistries.ENTITY_TYPES.getKey(e.getType()));
    }

    private static void tell(ServerPlayer player, String why, String english, Object... args) {
        player.displayClientMessage(Component.translatableWithFallback("message.dmzzero.senzu." + why, english, args), true);
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        for (ServerLevel l : event.getServer().getAllLevels()) if (SenzuSave.get(l).size() > 0) GROWING.add(l.dimension());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        GROWING.clear();
    }
}

package com.dmzzero.carts;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.mixin.AbstractMinecartAccess;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class CartPunch {
    private static final String ROLLING = "dmzzeroRolling";

    private CartPunch() {
    }

    public static double slowdown(AbstractMinecart cart, double usual) {
        CompoundTag tag = cart.getPersistentData();
        int left = tag.getInt(ROLLING);
        if (left <= 0) return usual;
        if (left == 1) tag.remove(ROLLING);
        else tag.putInt(ROLLING, left - 1);
        return 1;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttack(AttackEntityEvent event) {
        if (!(event.getTarget() instanceof AbstractMinecart cart) || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (!ZeroConfig.SERVER.cartPunch.get() || player.isSpectator() || player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) return;
        if (cart.hasPassenger(player) || !player.serverLevel().mayInteract(player, cart.blockPosition())) return;
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return;
        Vec3i way = way(cart, player.getLookAngle());
        if (way == null) return;
        event.setCanceled(true);
        push(player.serverLevel(), cart, way, CartMath.blocksPerSecond(data.getMeleeDamage(), ZeroConfig.SERVER.cartMaxSpeed.get()));
    }

    private static Vec3i way(AbstractMinecart cart, Vec3 look) {
        BlockPos at = cart.getCurrentRailPosition();
        BlockState state = cart.level().getBlockState(at);
        if (!cart.canUseRail() || !(state.getBlock() instanceof BaseRailBlock rail)) return null;
        Pair<Vec3i, Vec3i> ends = AbstractMinecartAccess.dmzzero$exits(rail.getRailDirection(state, cart.level(), at, cart));
        Vec3i first = ends.getFirst(), second = ends.getSecond();
        return CartMath.firstIsAhead(look.x, look.z, first.getX(), first.getZ(), second.getX(), second.getZ()) ? first : second;
    }

    private static void push(ServerLevel level, AbstractMinecart cart, Vec3i way, double blocksPerSecond) {
        double speed = CartMath.perTick(blocksPerSecond);
        cart.getPersistentData().putInt(ROLLING, CartMath.ticks(ZeroConfig.SERVER.cartRollSeconds.get()));
        cart.setDeltaMovement(way.getX() * speed, 0, way.getZ() * speed);
        cart.hasImpulse = true;
        cart.hurtMarked = true;
        level.sendParticles(ParticleTypes.CRIT, cart.getX(), cart.getY() + 0.4, cart.getZ(), 8, 0.3, 0.2, 0.3, 0.3);
        level.playSound(null, cart.getX(), cart.getY(), cart.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 0.8f, 1.0f);
        level.playSound(null, cart.getX(), cart.getY(), cart.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.15f, 1.4f);
    }
}

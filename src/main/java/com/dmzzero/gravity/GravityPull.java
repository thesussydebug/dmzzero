package com.dmzzero.gravity;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.mixin.AbstractArrowAccess;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.GeneralServerConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.IdentityHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class GravityPull {
    public static final TagKey<EntityType<?>> PULLED = TagKey.create(Registries.ENTITY_TYPE, new ResourceLocation(DMZZero.MOD_ID, "gravity_pulled"));
    private static final int COST = TickCost.id("world.gravityRoom");
    private static final Set<Room> ROOMS = new LinkedHashSet<>();

    private GravityPull() {
    }

    private record Room(ServerLevel level, AABB box, double gravity) {
    }

    public static void running(ServerLevel level, AABB box, double gravity) {
        GeneralServerConfig.GravityConfig config = ConfigManager.getServerConfig().getGravity();
        if (!ZeroConfig.SERVER.gravityPull.get() || !config.getEnabled() || !config.getMachineGravityEnabled()) return;
        ROOMS.add(new Room(level, box, gravity));
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ROOMS.isEmpty() || !(event.level instanceof ServerLevel level)) return;
        long start = TickCost.start();
        strongest(level).forEach(GravityPull::pull);
        ROOMS.removeIf(room -> room.level() == level);
        TickCost.add(COST, start);
    }

    private static Map<Entity, Double> strongest(ServerLevel level) {
        Map<Entity, Double> falling = new IdentityHashMap<>();
        for (Room room : ROOMS) {
            if (room.level() != level) continue;
            for (Entity entity : level.getEntities((Entity) null, room.box(), e -> room.box().contains(e.position()) && falls(level, e))) {
                falling.merge(entity, room.gravity(), Math::max);
            }
        }
        return falling;
    }

    private static boolean falls(ServerLevel level, Entity entity) {
        return entity.getType().is(PULLED) && !entity.onGround() && !entity.isNoGravity() && !entity.noPhysics && !entity.isPassenger()
                && !entity.isInFluidType() && !(entity instanceof AbstractArrow arrow && rests(arrow))
                && level.isPositionEntityTicking(entity.blockPosition());
    }

    private static boolean rests(AbstractArrow arrow) {
        return arrow.isNoPhysics() || ((AbstractArrowAccess) arrow).dmzzero$inGround();
    }

    private static void pull(Entity entity, double gravity) {
        Vec3 motion = entity.getDeltaMovement();
        double fall = PullMath.fall(motion.y, gravity, ZeroConfig.SERVER.gravityPullMax.get());
        if (fall == motion.y) return;
        entity.setDeltaMovement(motion.x, fall, motion.z);
        entity.hasImpulse = true;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ROOMS.clear();
    }
}

package com.dmzzero;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;

public final class Spots {
    private static final double SAFE_FALL = 3;

    private Spots() {
    }

    public static boolean free(Level level, Entity e, Vec3 at) {
        return level.isLoaded(BlockPos.containing(at)) && level.noCollision(e, box(e, at));
    }

    public static boolean safe(Level level, Entity e, Vec3 at, boolean flying) {
        AABB box = box(e, at);
        AABB below = new AABB(box.minX, box.minY - SAFE_FALL, box.minZ, box.maxX, box.minY, box.maxZ);
        AABB space = box.minmax(below);
        return inside(level.getWorldBorder(), box) && loaded(level, space) && level.noCollision(e, box) && !level.containsAnyLiquid(box)
                && level.getBlockStates(space).noneMatch(Spots::harmful)
                && (flying || !level.noCollision(e, below));
    }

    public static boolean clear(Entity e, Vec3 from, Vec3 to) {
        ClipContext line = new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e);
        return e.level().clip(line).getType() == HitResult.Type.MISS;
    }

    public static boolean loaded(Level level, AABB box) {
        return level.hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ));
    }

    public static void move(ServerPlayer p, ServerLevel to, Vec3 at, float yaw) {
        if (p.isPassenger()) p.stopRiding();
        if (p instanceof FakePlayer) p.moveTo(at.x, at.y, at.z, yaw, p.getXRot());
        else p.teleportTo(to, at.x, at.y, at.z, yaw, p.getXRot());
        p.fallDistance = 0;
        p.setDeltaMovement(Vec3.ZERO);
    }

    public static void moveMount(Entity mount, Vec3 at) {
        mount.teleportTo(at.x, at.y, at.z);
        mount.fallDistance = 0;
        mount.setDeltaMovement(Vec3.ZERO);
        if (mount.getControllingPassenger() instanceof ServerPlayer driver && !(driver instanceof FakePlayer)) {
            driver.connection.send(new ClientboundMoveVehiclePacket(mount));
        }
    }

    private static boolean harmful(BlockState s) {
        return WalkNodeEvaluator.isBurningBlock(s) || s.is(Blocks.NETHER_PORTAL) || s.is(Blocks.END_PORTAL) || s.is(Blocks.END_GATEWAY)
                || s.is(Blocks.CACTUS) || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.WITHER_ROSE) || s.is(Blocks.POWDER_SNOW);
    }

    private static boolean inside(WorldBorder border, AABB box) {
        return border.isWithinBounds(box.minX, box.minZ) && border.isWithinBounds(box.maxX, box.maxZ);
    }

    private static AABB box(Entity e, Vec3 at) {
        return e.getDimensions(e.getPose()).makeBoundingBox(at);
    }
}

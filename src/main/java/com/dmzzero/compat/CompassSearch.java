package com.dmzzero.compat;

import com.dmzzero.ZeroConfig;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.server.world.structure.helper.StructureLocator;
import com.dragonminez.server.world.structure.placement.BiomeAwareUniquePlacement;
import com.dragonminez.server.world.structure.placement.FixedStructurePlacement;
import com.dragonminez.server.world.structure.placement.UniqueNearSpawnPlacement;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

import java.util.List;

public final class CompassSearch {
    static final int SAME_SPOT = 128;
    private static Boolean testOn;

    private CompassSearch() {
    }

    public static void setTestOn(Boolean on) {
        testOn = on;
    }

    public static boolean handles(StructurePlacement placement) {
        return on() && unique(placement) && customOn();
    }

    private static boolean on() {
        return testOn != null ? testOn : ZeroConfig.SERVER.compassSearch.get();
    }

    static boolean unique(StructurePlacement placement) {
        return placement instanceof BiomeAwareUniquePlacement || placement instanceof FixedStructurePlacement
                || placement instanceof UniqueNearSpawnPlacement;
    }

    private static boolean customOn() {
        Boolean on = ConfigManager.getServerConfig().getWorldGen().getGenerateCustomStructures();
        return on == null || on;
    }

    public static Pair<BlockPos, Structure> find(ServerLevel level, List<Structure> structures, BlockPos from, List<BlockPos> found) {
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Pair<BlockPos, Structure> best = null;
        long bestDist = Long.MAX_VALUE;
        for (Structure structure : structures) {
            ResourceKey<Structure> key = registry.getResourceKey(structure).orElse(null);
            BlockPos pos = key == null ? null : StructureLocator.locateStructure(level, key, from);
            if (pos == null || seen(pos.getX(), pos.getZ(), found)) continue;
            long dist = flatDist(pos.getX(), pos.getZ(), from.getX(), from.getZ());
            if (dist < bestDist) {
                bestDist = dist;
                best = Pair.of(pos, structure);
            }
        }
        return best;
    }

    static boolean seen(int x, int z, List<BlockPos> found) {
        for (BlockPos p : found) {
            if (flatDist(x, z, p.getX(), p.getZ()) <= (long) SAME_SPOT * SAME_SPOT) return true;
        }
        return false;
    }

    static long flatDist(int x1, int z1, int x2, int z2) {
        long dx = x1 - x2, dz = z1 - z2;
        return dx * dx + dz * dz;
    }
}

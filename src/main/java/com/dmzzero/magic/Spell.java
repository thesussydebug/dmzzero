package com.dmzzero.magic;

import com.dragonminez.common.stats.StatsData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.common.ForgeConfigSpec;

public interface Spell {
    String id();

    String english();

    ForgeConfigSpec.BooleanValue toggle();

    String cast(ServerPlayer caster, StatsData data, long now);

    default boolean busy(ServerPlayer caster) {
        return false;
    }

    default void release(ServerPlayer caster) {
    }

    default void end(ServerPlayer caster, long now) {
    }

    default boolean holds(Entity entity) {
        return false;
    }
}

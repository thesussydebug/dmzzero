package com.dmzzero.impact;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.compat.FtbChunks;
import com.dmzzero.heal.HealBlame;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class KiGrief {
    private static final Map<Ask, Boolean> ANSWERS = new HashMap<>();
    private static int asked;

    private KiGrief() {
    }

    public static boolean claimRefuses(Level level, BlockPos pos, Entity source) {
        if (!FtbChunks.installed() || pos == null || !(level instanceof ServerLevel server) || !ZeroConfig.SERVER.ftbClaims.get()) return false;
        if (!(HealBlame.doer(source) instanceof ServerPlayer player)) return false;
        Ask ask = new Ask(player.getUUID(), server.dimension(), ChunkPos.asLong(pos), server.getBlockState(pos).getBlock());
        return ANSWERS.computeIfAbsent(ask, a -> {
            asked++;
            return FtbChunks.refuses(actorIn(server, player), pos);
        });
    }

    public static int asked() {
        return asked;
    }

    private static ServerPlayer actorIn(ServerLevel level, ServerPlayer player) {
        return player.level() == level ? player : FakePlayerFactory.get(level, player.getGameProfile());
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !ANSWERS.isEmpty()) ANSWERS.clear();
    }

    private record Ask(UUID player, ResourceKey<Level> level, long chunk, Block block) {
    }
}

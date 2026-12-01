package com.dmzzero.garden;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class CropHarvest {
    public static final TagKey<Block> CROPS = TagKey.create(Registries.BLOCK, new ResourceLocation(DMZZero.MOD_ID, "right_click_harvest"));
    private static Boolean testOn;

    private CropHarvest() {
    }

    public static void setTestOn(Boolean on) {
        testOn = on;
    }

    private static boolean on() {
        return testOn != null ? testOn : ZeroConfig.read(ZeroConfig.SERVER.cropHarvest, false);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || event.getUseBlock() == Event.Result.DENY) return;
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!picks(event.getEntity(), level, pos)) return;
        InteractionResult result = InteractionResult.SUCCESS;
        if (event.getEntity() instanceof ServerPlayer player) {
            List<ItemStack> drops = Block.getDrops(state, player.serverLevel(), pos, null, player, player.getMainHandItem());
            if (!takeOne(drops, seed(player.serverLevel(), pos, state))) return;
            result = harvest(player, player.serverLevel(), pos, state, drops) ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }
        event.setCanceled(true);
        event.setCancellationResult(result);
    }

    public static boolean picks(Player player, Level level, BlockPos pos) {
        return ripe(level.getBlockState(pos)) && on() && mayPick(player, level, pos);
    }

    private static boolean ripe(BlockState state) {
        return state.is(CROPS) && state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state);
    }

    private static boolean mayPick(Player player, Level level, BlockPos pos) {
        return !player.isSecondaryUseActive() && !player.isSpectator() && player.mayBuild() && level.mayInteract(player, pos);
    }

    private static Item seed(ServerLevel level, BlockPos pos, BlockState state) {
        return state.getBlock().getCloneItemStack(level, pos, state).getItem();
    }

    private static boolean harvest(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state, List<ItemStack> drops) {
        if (MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player)) || level.getBlockState(pos) != state) return false;
        level.setBlock(pos, ((CropBlock) state.getBlock()).getStateForAge(0), Block.UPDATE_ALL);
        for (ItemStack drop : drops) Block.popResource(level, pos, drop);
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        return true;
    }

    private static boolean takeOne(List<ItemStack> drops, Item seed) {
        for (ItemStack drop : drops) {
            if (!drop.is(seed)) continue;
            drop.shrink(1);
            return true;
        }
        return false;
    }
}

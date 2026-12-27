package com.dmzzero.bottle;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroRegistry;
import com.dragonminez.common.init.MainFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class BottleFill {
    private BottleFill() {
    }

    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickItem event) {
        if (!event.getItemStack().is(Items.GLASS_BOTTLE) || !ZeroConfig.read(ZeroConfig.SERVER.healingBottles, false)) return;
        Player player = event.getEntity();
        BlockHitResult hit = HealingBottle.aim(player);
        if (hit.getType() != HitResult.Type.BLOCK || !fillable(player, hit.getBlockPos())) return;
        fill(player, event.getHand(), event.getItemStack(), hit.getBlockPos());
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        event.setCanceled(true);
    }

    private static boolean fillable(Player player, BlockPos pool) {
        Level level = player.level();
        return level.getFluidState(pool).is(MainFluids.SOURCE_HEALING.get()) && level.mayInteract(player, pool);
    }

    private static void fill(Player player, InteractionHand hand, ItemStack bottle, BlockPos pool) {
        player.level().playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.NEUTRAL, 1.0F, 1.0F);
        if (!(player instanceof ServerPlayer)) return;
        player.level().gameEvent(player, GameEvent.FLUID_PICKUP, pool);
        player.awardStat(Stats.ITEM_USED.get(Items.GLASS_BOTTLE));
        player.setItemInHand(hand, ItemUtils.createFilledResult(bottle, player, new ItemStack(ZeroRegistry.HEALING_BOTTLE.get())));
    }
}

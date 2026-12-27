package com.dmzzero.bottle;

import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroRegistry;
import com.dmzzero.mixin.DispenserAccess;
import com.dragonminez.common.init.MainFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.gameevent.GameEvent;

public final class DispenserFill extends DefaultDispenseItemBehavior {
    private DispenserFill() {
    }

    public static void register() {
        DispenseItemBehavior before = DispenserAccess.dmzzero$behaviors().get(Items.GLASS_BOTTLE);
        DispenserFill fill = new DispenserFill();
        DispenserBlock.registerBehavior(Items.GLASS_BOTTLE,
                (source, bottles) -> facesPool(source) ? fill.dispense(source, bottles) : before.dispense(source, bottles));
    }

    private static boolean facesPool(BlockSource source) {
        if (!ZeroConfig.SERVER.healingBottles.get()) return false;
        BlockPos ahead = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
        return source.getLevel().getFluidState(ahead).getType().isSame(MainFluids.SOURCE_HEALING.get());
    }

    @Override
    protected ItemStack execute(BlockSource source, ItemStack bottles) {
        ItemStack filled = new ItemStack(ZeroRegistry.HEALING_BOTTLE.get());
        source.getLevel().gameEvent(null, GameEvent.FLUID_PICKUP, source.getPos());
        bottles.shrink(1);
        if (bottles.isEmpty()) return filled;
        if (source.<DispenserBlockEntity>getEntity().addItem(filled) < 0) super.execute(source, filled);
        return bottles;
    }
}

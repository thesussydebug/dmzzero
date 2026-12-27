package com.dmzzero.mixin;

import com.dmzzero.station.KikonoSlots;
import com.dragonminez.common.init.menu.menutypes.KikonoStationMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(KikonoStationMenu.class)
public abstract class KikonoMenuMixin {
    @Shadow(remap = false)
    @Final
    private Level level;

    @ModifyArg(method = "quickMoveStack", require = 0, index = 1, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/dragonminez/common/init/menu/menutypes/KikonoStationMenu;moveItemStackTo(Lnet/minecraft/world/item/ItemStack;IIZ)Z"))
    private int dmzzero$firstSlot(ItemStack stack, int first, int end, boolean reverse) {
        int own = KikonoSlots.ownSlot(level, stack);
        return own == KikonoSlots.NONE ? first : own;
    }

    @ModifyArg(method = "quickMoveStack", require = 0, index = 2, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/dragonminez/common/init/menu/menutypes/KikonoStationMenu;moveItemStackTo(Lnet/minecraft/world/item/ItemStack;IIZ)Z"))
    private int dmzzero$endSlot(ItemStack stack, int first, int end, boolean reverse) {
        int own = KikonoSlots.ownSlot(level, stack);
        return own == KikonoSlots.NONE ? end : own + 1;
    }
}

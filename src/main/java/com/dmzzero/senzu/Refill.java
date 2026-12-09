package com.dmzzero.senzu;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dragonminez.common.init.item.consumables.SenzuBagItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Refill {
    private static int refills;

    private Refill() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !ZeroConfig.SERVER.senzuRefill.get()) return;
        if (!event.getResultStack().isEmpty() || !player.isUsingItem() || !player.getUseItem().isEmpty()) return;
        ItemStack eaten = event.getItem();
        if (eaten.isEmpty() || !SenzuBagItem.isAllowed(eaten)) return;
        ItemStack next = take(player, eaten);
        if (next.isEmpty()) return;
        event.setResultStack(next);
        refills++;
    }

    public static ItemStack take(Player player, ItemStack kind) {
        CompoundTag saved = kind.copyWithCount(1).save(new CompoundTag());
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack bag = inventory.getItem(i);
            CompoundTag contents = bag.getTag();
            if (contents == null) continue;
            boolean taken = bag.getItem() instanceof BottomlessBagItem
                    ? BottomlessBagItem.on() && BagTake.fromBottomless(contents, saved)
                    : bag.getItem() instanceof SenzuBagItem && BagTake.fromDmzBag(contents, saved);
            if (taken) return kind.copyWithCount(1);
        }
        return ItemStack.EMPTY;
    }

    public static int refills() {
        return refills;
    }
}

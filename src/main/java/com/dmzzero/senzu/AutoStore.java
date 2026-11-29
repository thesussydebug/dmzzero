package com.dmzzero.senzu;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.mixin.ItemEntityAccess;
import com.dragonminez.common.init.item.consumables.SenzuBagItem;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

// senzu beans a player picks up go into a senzu bag they carry. /dmzzero senzustore off|on is each player's choice,
// kept in PlayerPersisted.dmzzero.noSenzuStore
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class AutoStore {
    private static final String ROOT = "dmzzero";
    private static final String OFF = "noSenzuStore";

    private AutoStore() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("dmzzero")
                .then(Commands.literal("senzustore")
                        .then(Commands.literal("on").executes(ctx -> set(ctx.getSource(), true)))
                        .then(Commands.literal("off").executes(ctx -> set(ctx.getSource(), false)))));
    }

    // low, so a claim or protection mod that refuses the pickup goes first
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onPickup(EntityItemPickupEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getResult() != Event.Result.DEFAULT) return;
        ItemEntity item = event.getItem();
        ItemStack beans = item.getItem();
        if (!SenzuBagItem.isAllowed(beans) || !ZeroConfig.SERVER.senzuAutoStore.get() || off(player)) return;
        // vanilla only checks who the item is meant for after this event
        UUID target = ((ItemEntityAccess) item).dmzzero$target();
        if (target != null && !target.equals(player.getUUID())) return;
        // with all of it stored, allow: vanilla then finishes the pickup with nothing left to add
        if (store(player, beans) > 0 && beans.isEmpty()) event.setResult(Event.Result.ALLOW);
    }

    /** Moves as many of the beans as fit into the senzu bags the player carries, shrinking the stack. */
    public static int store(Player player, ItemStack beans) {
        int before = beans.getCount();
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize() && !beans.isEmpty(); i++) {
            ItemStack bag = inventory.getItem(i);
            if (bag.getItem() instanceof BottomlessBagItem) {
                if (BottomlessBagItem.on()) BottomlessBagItem.insert(bag, beans);
            } else if (bag.getItem() instanceof SenzuBagItem) {
                intoDmzBag(bag, beans, player);
            }
        }
        return before - beans.getCount();
    }

    // dmz's own right-click onto a slot, with a throwaway slot holding the beans, so its rules and 64-bean limit apply
    private static void intoDmzBag(ItemStack bag, ItemStack beans, Player player) {
        SimpleContainer holder = new SimpleContainer(1);
        holder.setItem(0, beans);
        bag.getItem().overrideStackedOnOther(bag, new Slot(holder, 0, 0, 0), ClickAction.SECONDARY, player);
    }

    public static boolean off(CompoundTag persisted) {
        return persisted.getCompound(ROOT).getBoolean(OFF);
    }

    public static void setOff(CompoundTag persisted, boolean off) {
        CompoundTag root = persisted.getCompound(ROOT);
        if (off) root.putBoolean(OFF, true);
        else root.remove(OFF);
        persisted.put(ROOT, root);
    }

    public static boolean off(Player player) {
        return off(player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG));
    }

    private static int set(CommandSourceStack source, boolean on) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        CompoundTag persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        setOff(persisted, !on);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
        MutableComponent line = on
                ? Component.translatableWithFallback("command.dmzzero.senzustore.on",
                "Senzu you pick up go into your Senzu Bag. /dmzzero senzustore off stops that.")
                : Component.translatableWithFallback("command.dmzzero.senzustore.off",
                "Senzu you pick up stay out of your Senzu Bag. /dmzzero senzustore on puts them in again.");
        if (!ZeroConfig.SERVER.senzuAutoStore.get()) {
            line.append(Component.literal(" ")).append(Component.translatableWithFallback("command.dmzzero.senzustore.server_off",
                    "(The server has this turned off.)").withStyle(ChatFormatting.GRAY));
        }
        source.sendSuccess(() -> line, false);
        return on ? 1 : 0;
    }
}

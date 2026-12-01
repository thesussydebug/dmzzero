package com.dmzzero.client;

import com.dmzzero.ZeroConfig;
import com.dragonminez.common.dragonball.DragonRadarDefinition;
import com.dragonminez.common.init.MainItems;
import com.dragonminez.common.init.item.DragonRadarItem;
import com.dragonminez.server.world.dimension.NamekDimension;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class PocketRadar {
    private PocketRadar() {
    }

    public static ItemStack shown(ItemStack mainHand) {
        Player player = Minecraft.getInstance().player;
        if (player == null || !ZeroConfig.CLIENT.pocketRadar.get()) return mainHand;
        ResourceKey<Level> dimension = player.level().dimension();
        if (works(mainHand, dimension) || works(player.getOffhandItem(), dimension)) return mainHand;
        for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
            ItemStack carried = player.getInventory().getItem(slot);
            if (works(carried, dimension)) return carried;
        }
        return mainHand;
    }

    private static boolean works(ItemStack stack, ResourceKey<Level> dimension) {
        Item item = stack.getItem();
        if (item == MainItems.FUSED_DBALL_RADAR_ITEM.get()) return true;
        if (item == MainItems.DBALL_RADAR_ITEM.get()) return dimension == Level.OVERWORLD;
        if (item == MainItems.NAMEKDBALL_RADAR_ITEM.get()) return dimension == NamekDimension.NAMEK_KEY;
        if (!(item instanceof DragonRadarItem radar)) return false;
        DragonRadarDefinition definition = radar.getDefinition();
        return definition != null && definition.getBallSetId() != null && definition.supportsDimension(dimension);
    }
}

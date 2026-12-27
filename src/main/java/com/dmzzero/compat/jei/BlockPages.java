package com.dmzzero.compat.jei;

import com.dmzzero.ZeroConfig;
import com.dmzzero.compat.jei.InfoPages.Page;
import com.dmzzero.garden.SenzuMath;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.GeneralServerConfig;
import com.dragonminez.common.init.MainBlocks;
import com.dragonminez.common.init.MainItems;
import com.dragonminez.common.init.MainRecipes;
import com.dragonminez.server.recipes.KikonoRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

final class BlockPages {
    private BlockPages() {
    }

    static List<Page> all() {
        List<Page> pages = new ArrayList<>();
        if (!ZeroConfig.CLIENT.jeiBlocks.get()) return pages;
        pages.add(page(MainBlocks.FUEL_GENERATOR.get(),
                InfoPages.text("fuel_generator", "Burns furnace fuel into Star Energy for the machines touching it, or linked to it by Energy Cables."),
                InfoPages.text("fuel_generator_full", "It holds %s Star Energy. When it's full, the fuel already burning goes to waste.", JeiText.number(1000))));
        pages.add(page(MainBlocks.ENERGY_CABLE.get(),
                InfoPages.text("energy_cable", "Carries Star Energy from a Fuel Generator to DragonMineZ's machines. It doesn't feed other mods' blocks.")));
        addStation(pages);
        addGravity(pages);
        pages.add(page(MainItems.PUNCH_MACHINE_ITEM.get(),
                InfoPages.text("punch_machine", "Place it and hit it to see your damage and your damage per second. Crouch and hit it to pick it up.")));
        pages.add(page(MainBlocks.NAMEK_KIKONO_ORE.get(),
                InfoPages.text("kikono_ore", "Found under Namek, at Y 32 and below. You need a diamond pickaxe or better.")));
        pages.add(page(MainBlocks.GETE_ORE.get(),
                InfoPages.text("gete_debris", "Found deep under Namek, between Y -64 and -16. You need a netherite pickaxe.")));
        pages.add(page(MainBlocks.MAJILITE_ORE.get(),
                InfoPages.text("majilite_ore", "Found in the rocks of the Second Demon World, between Y 288 and 348. You need an iron pickaxe or better.")));
        return pages;
    }

    private static void addStation(List<Page> pages) {
        int cost = craftCost();
        if (cost <= 0) return;
        pages.add(page(MainBlocks.KIKONO_STATION.get(),
                InfoPages.text("kikono_station", "Crafting here uses Star Energy, up to %s for one craft.", JeiText.number(cost)),
                InfoPages.text("kikono_station_power", "Place a Fuel Generator against it, or link the two with Energy Cables.")));
    }

    private static int craftCost() {
        Level level = Minecraft.getInstance().level;
        if (level == null) return 0;
        return level.getRecipeManager().getAllRecipesFor(MainRecipes.KIKONO_TYPE.get()).stream()
                .mapToInt(KikonoRecipe::getEnergyCost).max().orElse(0);
    }

    private static void addGravity(List<Page> pages) {
        GeneralServerConfig.GravityConfig config = ConfigManager.getServerConfig().getGravity();
        if (!config.getMachineGravityEnabled()) return;
        pages.add(page(MainBlocks.GRAVITY_DEVICE.get(),
                InfoPages.text("gravity_device", "Raises the gravity in a closed room, %s to %s blocks long on every side. Doors and trapdoors count as walls.",
                        config.getDeviceMinRoomSize(), config.getDeviceMaxRoomSize()),
                InfoPages.text("gravity_device_energy", "It goes up to %sx gravity, uses %s Star Energy a second for each 1x, and holds %s.",
                        JeiText.number(config.getDeviceMaxGravity()), SenzuMath.plain(config.getDeviceEnergyPerGravityPerSecond()),
                        JeiText.number(config.getDeviceEnergyCapacity()))));
    }

    private static Page page(ItemLike block, Component... lines) {
        return new Page(new ItemStack(block), List.of(lines));
    }
}

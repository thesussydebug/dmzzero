package com.dmzzero.compat.jei;

import com.dmzzero.ZeroConfig;
import com.dmzzero.station.KikonoSlots;
import com.dragonminez.common.compat.KikonoStationCategory;
import com.dragonminez.common.init.MainMenus;
import com.dragonminez.common.init.menu.menutypes.KikonoStationMenu;
import com.dragonminez.server.recipes.KikonoRecipe;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferInfo;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

import java.util.List;
import java.util.Optional;

final class KikonoTransfer implements IRecipeTransferInfo<KikonoStationMenu, KikonoRecipe> {

    @Override
    public Class<? extends KikonoStationMenu> getContainerClass() {
        return KikonoStationMenu.class;
    }

    @Override
    public Optional<MenuType<KikonoStationMenu>> getMenuType() {
        return Optional.of(MainMenus.KIKONO_STATION_MENU.get());
    }

    @Override
    public RecipeType<KikonoRecipe> getRecipeType() {
        return KikonoStationCategory.TYPE;
    }

    @Override
    public boolean canHandle(KikonoStationMenu menu, KikonoRecipe recipe) {
        return ZeroConfig.CLIENT.jeiKikono.get() && menu.slots.size() > KikonoSlots.OUTPUT;
    }

    @Override
    public List<Slot> getRecipeSlots(KikonoStationMenu menu, KikonoRecipe recipe) {
        return menu.slots.subList(KikonoSlots.GRID, KikonoSlots.OUTPUT);
    }

    @Override
    public List<Slot> getInventorySlots(KikonoStationMenu menu, KikonoRecipe recipe) {
        return menu.slots.subList(0, KikonoSlots.GRID);
    }
}

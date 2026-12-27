package com.dmzzero.compat.jei;

import com.dmzzero.ZeroConfig;
import com.dragonminez.client.init.menu.screens.FuelGeneratorScreen;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;

import java.util.Collection;
import java.util.List;

final class FuelClick implements IGuiContainerHandler<FuelGeneratorScreen> {
    private static final IGuiClickableArea FLAME = IGuiClickableArea.createBasic(80, 18, 16, 16, FuelCategory.TYPE);

    @Override
    public Collection<IGuiClickableArea> getGuiClickableAreas(FuelGeneratorScreen screen, double mouseX, double mouseY) {
        return ZeroConfig.CLIENT.jeiBlocks.get() ? List.of(FLAME) : List.of();
    }
}

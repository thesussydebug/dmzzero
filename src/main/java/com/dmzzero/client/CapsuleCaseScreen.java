package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroRegistry;
import com.dmzzero.capsule.CapsuleCaseMenu;
import com.dmzzero.capsule.CaseStore;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

// the open capsule case: the lid's numbered labels over the compartments they belong to, then the player's inventory
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class CapsuleCaseScreen extends AbstractContainerScreen<CapsuleCaseMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(DMZZero.MOD_ID, "textures/gui/capsule_case.png");
    private static final int INK = 0x17322E;
    private static final int MARGIN = 8;
    private static final int LABELS_X = 10;
    private static final int LABELS_Y = 16;
    private static final int LABEL_W = 26;
    private static final int LABEL_H = 22;
    // right of the screen in the texture: the labels with light on them, three to a row, then the capsules drawn in
    // empty compartments, four to a row
    private static final int SPARE_U = 176;
    private static final int LIT_PER_ROW = 3;
    private static final int CAPSULES_V = 88;
    private static final int CAPSULES_PER_ROW = 4;
    private static final int ITEM = 16;

    public CapsuleCaseScreen(CapsuleCaseMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 232;
        titleLabelX = MARGIN;
        titleLabelY = 4;
        inventoryLabelX = MARGIN;
        inventoryLabelY = 139;
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(ZeroRegistry.CAPSULE_CASE_MENU.get(), CapsuleCaseScreen::new));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        for (int i = 0; i < CaseStore.COMPARTMENTS; i++) {
            Slot slot = menu.getSlot(i);
            if (slot.hasItem()) continue;
            graphics.blit(TEXTURE, leftPos + slot.x, topPos + slot.y, SPARE_U + i % CAPSULES_PER_ROW * ITEM,
                    CAPSULES_V + i / CAPSULES_PER_ROW * ITEM, ITEM, ITEM);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        if (hoveredSlot != null && hoveredSlot.index < CaseStore.COMPARTMENTS) lightLabel(graphics, hoveredSlot.index);
        graphics.drawString(font, Language.getInstance().getVisualOrder(fit(title)), titleLabelX, titleLabelY, INK, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, INK, false);
    }

    // light falls on the label of the compartment under the mouse, which shows the two belong together
    private void lightLabel(GuiGraphics graphics, int compartment) {
        graphics.blit(TEXTURE, LABELS_X + compartment % CapsuleCaseMenu.COLUMNS * LABEL_W,
                LABELS_Y + compartment / CapsuleCaseMenu.COLUMNS * LABEL_H,
                SPARE_U + compartment % LIT_PER_ROW * LABEL_W, compartment / LIT_PER_ROW * LABEL_H, LABEL_W, LABEL_H);
    }

    // a case renamed on an anvil can have a name wider than its lid
    private FormattedText fit(Component name) {
        int width = imageWidth - 2 * MARGIN;
        if (font.width(name) <= width) return name;
        return FormattedText.composite(font.substrByWidth(name, width - font.width("...")), FormattedText.of("..."));
    }
}

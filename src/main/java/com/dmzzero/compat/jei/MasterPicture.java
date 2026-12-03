package com.dmzzero.compat.jei;

import com.dragonminez.common.init.entities.MastersEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

final class MasterPicture {
    private MasterPicture() {
    }

    static void draw(GuiGraphics graphics, MastersEntity npc, MasterLayout layout) {
        float height = npc.getType().getHeight() * npc.getScale();
        int scale = layout.pictureScale(npc.getType().getWidth() * npc.getScale(), height);
        int feet = layout.pictureFeet(height, scale);
        if (Minecraft.getInstance().player != null) npc.tickCount = Minecraft.getInstance().player.tickCount;
        Matrix4f pose = graphics.pose().last().pose();
        int left = Math.round(pose.m30()), top = Math.round(pose.m31()) + layout.top();
        graphics.enableScissor(left, top, left + MasterLayout.PICTURE_WIDTH, top + layout.space());
        try {
            InventoryScreen.renderEntityInInventory(graphics, MasterLayout.PICTURE_WIDTH / 2, feet, scale, new Quaternionf().rotateZ((float) Math.PI), null, npc);
        } finally {
            graphics.disableScissor();
        }
    }
}

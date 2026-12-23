package com.dmzzero.client;

import com.dragonminez.client.gui.buttons.CustomTextureButton;
import com.dragonminez.client.util.TextUtil;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.function.IntConsumer;

public final class ArrowRow {
    public static final int LEFT_X = 10;
    public static final int RIGHT_X = 121;
    public static final int VALUE = 11;
    public static final int NOTE = 20;
    public static final int WHITE = 0xFFFFFFFF;
    public static final int MUTED = 0xFFCCCCCC;
    static final int GOLD = 0xFFFFD700;
    static final ResourceLocation BUTTONS = new ResourceLocation("dragonminez", "textures/gui/buttons/characterbuttons.png");
    private static final Style DMZ_STYLE = Style.EMPTY.withFont(new ResourceLocation("dragonminez", "smooth"));
    private static final int CENTER = 70;
    private static final int WIDTH = 92;
    private static final float SMALLEST_TEXT = 0.7f;
    private static final float NOTE_TEXT = 0.8f;

    private final Component label;
    private final CustomTextureButton left;
    private final CustomTextureButton right;

    public ArrowRow(Component label, IntConsumer change) {
        this.label = label;
        left = arrow(true, label, change);
        right = arrow(false, label, change);
    }

    private static CustomTextureButton arrow(boolean left, Component label, IntConsumer change) {
        Component message = left ? Component.translatableWithFallback("gui.dmzzero.blast.previous", "%s, previous", label)
                : Component.translatableWithFallback("gui.dmzzero.blast.next", "%s, next", label);
        int u = left ? 32 : 20;
        return new CustomTextureButton.Builder().size(10, 15).texture(BUTTONS).textureCoords(u, 0, u, 14).textureSize(8, 14)
                .message(message).onPress(b -> change.accept(left ? -1 : 1)).build();
    }

    public CustomTextureButton left() {
        return left;
    }

    public CustomTextureButton right() {
        return right;
    }

    public List<CustomTextureButton> arrows() {
        return List.of(left, right);
    }

    public void place(int y) {
        arrows().forEach(arrow -> arrow.setY(y + VALUE - 3));
    }

    public void show(boolean shown) {
        arrows().forEach(arrow -> arrow.visible = shown);
    }

    public void render(GuiGraphics g, Font font, int y, Component value, int color, Component note) {
        TextUtil.drawCenteredStringWithBorder(g, font, label, CENTER, y, GOLD);
        renderFitted(g, font, value, y + VALUE, 1f, color);
        if (note != null) renderNote(g, font, note, y);
    }

    static void renderNote(GuiGraphics g, Font font, Component note, int y) {
        renderFitted(g, font, note, y + NOTE, NOTE_TEXT, MUTED);
    }

    static void renderFitted(GuiGraphics g, Font font, Component text, int y, float largest, int color) {
        renderFitted(g, font, text, CENTER, y, WIDTH, largest, color);
    }

    public static void renderFitted(GuiGraphics g, Font font, Component text, int centerX, int y, int width, float largest, int color) {
        float scale = Math.max(SMALLEST_TEXT, Math.min(largest, width / (float) font.width(text)));
        Component fitted = font.width(text) * scale <= width ? text
                : dmzFont(Component.literal(font.substrByWidth(text, (int) (width / scale) - font.width("...")).getString() + "..."));
        g.pose().pushPose();
        g.pose().translate(centerX, y + (1 - scale) * font.lineHeight / 2f, 0);
        g.pose().scale(scale, scale, 1);
        TextUtil.drawCenteredStringWithBorder(g, font, fitted, 0, 0, color);
        g.pose().popPose();
    }

    public static MutableComponent dmzFont(MutableComponent text) {
        return text.withStyle(DMZ_STYLE);
    }
}

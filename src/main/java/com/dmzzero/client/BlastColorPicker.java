package com.dmzzero.client;

import com.dmzzero.blast.BlastColor;
import com.dragonminez.client.gui.buttons.ColorSlider;
import com.dragonminez.client.util.ColorUtils;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.IntConsumer;

final class BlastColorPicker {
    static final int WIDTH = 111;
    private static final int SLIDER_HEIGHT = 10;
    private static final int HEX_HEIGHT = 12;
    private static final int PITCH = 13;
    private static final int FULL = 100;

    private final IntConsumer changed;
    private final ColorSlider hue = slider("hue", ColorSlider.Gradient.HUE, 0, 360);
    private final ColorSlider saturation = slider("saturation", ColorSlider.Gradient.SATURATION, FULL, 0);
    private final ColorSlider value = slider("value", ColorSlider.Gradient.VALUE, FULL, 0);
    private final EditBox hex;
    private boolean showing;

    BlastColorPicker(Font font, IntConsumer changed) {
        this.changed = changed;
        hex = new EditBox(font, 0, 0, WIDTH, HEX_HEIGHT, Component.translatable("gui.dragonminez.common.hex"));
        hex.setMaxLength(7);
        hex.setResponder(this::typed);
    }

    private ColorSlider slider(String name, ColorSlider.Gradient gradient, int from, int to) {
        return new ColorSlider.Builder().size(WIDTH, SLIDER_HEIGHT).range(from, to).value(from).gradient(gradient)
                .message(Component.translatable("gui.dragonminez.customization." + name)).onValueChange(v -> slid()).build();
    }

    List<AbstractWidget> widgets() {
        return List.of(hue, saturation, value, hex);
    }

    void place(int y) {
        int at = y;
        for (AbstractWidget widget : widgets()) {
            widget.setY(at);
            at += PITCH;
        }
    }

    void setVisible(boolean visible) {
        for (AbstractWidget widget : widgets()) widget.visible = visible;
        if (!visible) hex.setFocused(false);
    }

    void tick() {
        hex.tick();
    }

    void show(int rgb) {
        showing = true;
        slideTo(rgb);
        hex.setValue(BlastColor.hex(rgb));
        showing = false;
    }

    private void slideTo(int rgb) {
        float[] hsv = ColorUtils.rgbToHsv(rgb >> 16 & 0xFF, rgb >> 8 & 0xFF, rgb & 0xFF);
        hue.setValue(Math.round(hsv[0]));
        saturation.setValue(Math.round(hsv[1]));
        value.setValue(Math.round(hsv[2]));
        shade(hsv[0], hsv[1]);
    }

    private void shade(float h, float s) {
        saturation.setCurrentHue(h);
        value.setCurrentHue(h);
        value.setCurrentSaturation(s);
    }

    private void slid() {
        if (showing) return;
        shade(hue.getValue(), saturation.getValue());
        int rgb = ColorUtils.hexToInt(ColorUtils.hsvToHex(hue.getValue(), saturation.getValue(), value.getValue()));
        showing = true;
        hex.setValue(BlastColor.hex(rgb));
        showing = false;
        changed.accept(rgb);
    }

    private void typed(String text) {
        int rgb = BlastColor.parse(text);
        if (showing || rgb == BlastColor.NONE) return;
        slideTo(rgb);
        changed.accept(rgb);
    }
}

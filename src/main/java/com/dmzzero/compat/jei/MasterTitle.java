package com.dmzzero.compat.jei;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

record MasterTitle(Component name, List<FormattedCharSequence> lines, boolean cut) {
    static MasterTitle of(Font font, Component name, int width) {
        boolean cut = JeiText.wrap(font, List.of(name), width, Integer.MAX_VALUE).size() > MasterLayout.MAX_TITLE_LINES;
        return new MasterTitle(name, JeiText.wrap(font, List.of(name), width, MasterLayout.MAX_TITLE_LINES), cut);
    }
}

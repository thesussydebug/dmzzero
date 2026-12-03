package com.dmzzero.compat.jei;

import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

record MasterRow(SkillEntry skill, List<Component> facts, List<FormattedCharSequence> lines) {
    int height() {
        return MasterLayout.rowHeight(lines.size());
    }
}

package com.dmzzero.compat.jei;

import net.minecraft.util.FormattedCharSequence;

import java.util.List;

final class MasterPage {
    final String master;
    final MasterTitle title;
    final List<FormattedCharSequence> marker;
    final MasterLayout layout;
    final List<MasterRow> rows;

    MasterPage(String master, MasterTitle title, List<FormattedCharSequence> marker, MasterLayout layout, List<MasterRow> rows) {
        this.master = master;
        this.title = title;
        this.marker = marker;
        this.layout = layout;
        this.rows = rows;
    }

    int rowTop(int row) {
        int top = layout.top();
        for (MasterRow above : rows.subList(0, row)) top += above.height() + MasterLayout.ROW_GAP;
        return top;
    }
}

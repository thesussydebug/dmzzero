package com.dmzzero.compat.jei;

record SlotRows(int slots) {
    static final int SLOT = 18;
    static final int SCROLL_COLUMNS = 8;
    private static final int COLUMNS = 9;
    private static final int MAX_ROWS = 2;

    boolean scrolls() {
        return slots > COLUMNS * MAX_ROWS;
    }

    int rows() {
        return Math.min(MAX_ROWS, (slots + COLUMNS - 1) / COLUMNS);
    }

    int height() {
        return rows() * SLOT;
    }

    int x(int slot) {
        return slot % COLUMNS * SLOT;
    }

    int y(int slot) {
        return slot / COLUMNS * SLOT;
    }
}

package com.dmzzero.compat.jei;

record WishLayout(SlotRows balls, SlotRows items) {
    static final int WIDTH = 170;
    static final int HEIGHT = 125;
    private static final int GAP = 4;

    static WishLayout of(int balls, int items) {
        return new WishLayout(new SlotRows(balls), new SlotRows(items));
    }

    int textY() {
        return balls.slots() == 0 ? 0 : balls.height() + GAP;
    }

    int textHeight() {
        return (items.slots() == 0 ? HEIGHT : itemsY() - GAP) - textY();
    }

    int itemsY() {
        return HEIGHT - items.height();
    }
}

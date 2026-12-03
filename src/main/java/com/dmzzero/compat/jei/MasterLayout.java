package com.dmzzero.compat.jei;

record MasterLayout(int titleLines, boolean hasPicture) {
    static final int WIDTH = 170;
    static final int HEIGHT = 125;
    static final int LINE = 9;
    static final int ROW_GAP = 2;
    static final int MAX_TITLE_LINES = 3;
    static final int PICTURE_WIDTH = 40;
    private static final int SLOT = 18;
    private static final int GAP = 4;
    private static final int FEET_ROOM = 4;
    private static final float PICTURE_ROOM = 1.2f;
    private static final float HEAD_ROOM = 1.45f;

    static int markerWidth(int textWidth) {
        return Math.min(textWidth, WIDTH / 2);
    }

    static int titleWidth(int markerWidth) {
        return WIDTH - markerWidth - GAP;
    }

    static int rowHeight(int lines) {
        return Math.max(SLOT, lines * LINE);
    }

    static int textOffset(int lines) {
        return (rowHeight(lines) - lines * LINE) / 2 + 1;
    }

    int top() {
        return Math.min(titleLines, MAX_TITLE_LINES) * LINE + GAP;
    }

    int space() {
        return HEIGHT - top();
    }

    int slotX() {
        return hasPicture ? PICTURE_WIDTH + GAP : 0;
    }

    int textX() {
        return slotX() + SLOT + GAP;
    }

    int textWidth() {
        return WIDTH - textX();
    }

    int maxLines() {
        return space() / LINE;
    }

    int pictureScale(float width, float height) {
        float across = PICTURE_WIDTH / (Math.max(1f, width) * PICTURE_ROOM);
        float down = (space() - FEET_ROOM) / (Math.max(1f, height) * HEAD_ROOM);
        return (int) Math.min(across, down);
    }

    int pictureFeet(float height, int scale) {
        return top() + Math.min(space() - FEET_ROOM, Math.round(scale * height * HEAD_ROOM));
    }
}

package com.dmzzero.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

// a menu that is a search box over a list of rows. a subclass finds the rows, draws them and gives each its button
abstract class SearchListScreen extends Screen {
    protected static final int ROW = 24;
    protected static final int GOLD = 0xFFD700;
    protected static final int WHITE = 0xFFFFFF;
    // 5:1 even over a bright snowy world, which shows through the dark background
    protected static final int MUTED = 0xC8C8C8;
    private static final int TOP = 66;
    private static final int ROW_EVEN = 0x60000000;
    private static final int ROW_ODD = 0x40000000;

    private String query = "";
    private EditBox search;
    private boolean typing = true;
    private int scroll;
    // a rebuild drops focus, so a Page Up or Down moves it to the first button on the new page
    private boolean paged;

    protected SearchListScreen(Component title) {
        super(title);
    }

    /** The grey text in the empty search box. */
    protected abstract Component searchHint();

    /** The line under the title, left of any header button. */
    protected abstract Component headline();

    /** Finds the rows this search leaves. */
    protected abstract void find(String query);

    protected abstract int rowCount();

    /** A row's button inside the list's right edge, or null for a row that has none. {@code y} is the row's top. */
    protected abstract Button rowButton(int row, int right, int y);

    protected abstract void drawRow(GuiGraphics g, int row, int left, int y, int width);

    /** Buttons between the title and the search box. */
    protected void addHeaderButtons(int right) {
    }

    protected int rowColor(int row) {
        return row % 2 == 0 ? ROW_EVEN : ROW_ODD;
    }

    /** False while something else takes the list's place, so the wheel and the page keys leave it alone. */
    protected boolean listShown() {
        return true;
    }

    protected final String query() {
        return query;
    }

    final EditBox searchBox() {
        return search;
    }

    /** Looks the rows up again and keeps the search, the place in the list and the focus on the box. */
    protected final void reload() {
        find(query);
        refresh();
    }

    protected final void rebuild(boolean focusSearch) {
        typing = focusSearch;
        rebuildWidgets();
    }

    private void refresh() {
        rebuild(search != null && search.isFocused());
    }

    private void searched(String value) {
        if (value.equals(query)) return;
        query = value;
        scroll = 0;
        reload();
    }

    protected final int listWidth() {
        return Math.min(width - 16, 460);
    }

    protected final int left() {
        return (width - listWidth()) / 2;
    }

    protected final String fit(String text, int maxWidth) {
        if (font.width(text) <= maxWidth) return text;
        return font.plainSubstrByWidth(text, Math.max(0, maxWidth - font.width("..."))) + "...";
    }

    private int visibleRows() {
        return Math.max(1, (height - TOP - 36) / ROW);
    }

    private int maxScroll() {
        return Math.max(0, rowCount() - visibleRows());
    }

    private int lastShown() {
        return Math.min(rowCount(), scroll + visibleRows());
    }

    private int rowTop(int row) {
        return TOP + (row - scroll) * ROW;
    }

    /** The row under a point, or -1. */
    protected final int rowAt(double x, double y) {
        if (x < left() || x >= left() + listWidth() || y < TOP) return -1;
        int row = scroll + (int) (y - TOP) / ROW;
        return row < lastShown() ? row : -1;
    }

    @Override
    protected void init() {
        int left = left(), right = left + listWidth();
        scroll = Math.min(scroll, maxScroll());
        if (search == null) {
            search = new EditBox(font, left, 42, listWidth(), 16, Component.translatableWithFallback("gui.dmzzero.list.search", "Search"));
            search.setMaxLength(64);
            search.setHint(searchHint());
            search.setValue(query);
            search.setResponder(this::searched);
        }
        // added top to bottom, so Tab follows the layout
        addHeaderButtons(right);
        search.setX(left);
        search.setWidth(listWidth());
        addRenderableWidget(search);
        if (typing) setFocused(search);
        for (int row = scroll; row < lastShown(); row++) {
            Button button = rowButton(row, right, rowTop(row));
            if (button == null) continue;
            addRenderableWidget(button);
            if (paged && !typing) {
                setFocused(button);
                paged = false;
            }
        }
        addRenderableWidget(Button.builder(Component.translatableWithFallback("gui.dmzzero.list.close", "Close"), b -> onClose())
                .bounds(width / 2 - 40, height - 26, 80, 20).build());
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (listShown() && (key == GLFW.GLFW_KEY_PAGE_DOWN || key == GLFW.GLFW_KEY_PAGE_UP)) {
            // Tab only reaches the rows on screen, so the keyboard needs its own way down the list
            paged = true;
            scrollTo(scroll + (key == GLFW.GLFW_KEY_PAGE_DOWN ? visibleRows() : -visibleRows()));
            paged = false;
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    // vanilla focuses a button after its press, even when the press rebuilt the menu without it
    @Override
    public void setFocused(GuiEventListener listener) {
        if (listener == null || children().contains(listener)) super.setFocused(listener);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (listShown()) scrollTo(scroll - (int) Math.signum(delta) * 3);
        return true;
    }

    private void scrollTo(int row) {
        int next = Mth.clamp(row, 0, maxScroll());
        if (next != scroll) {
            scroll = next;
            refresh();
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        drawContents(g);
        super.render(g, mouseX, mouseY, partialTick);
    }

    /** Everything that isn't a widget. */
    protected void drawContents(GuiGraphics g) {
        int left = left(), width = listWidth();
        g.drawCenteredString(font, title, this.width / 2, 8, GOLD);
        g.drawString(font, headline(), left, 26, WHITE);
        for (int row = scroll; row < lastShown(); row++) {
            int y = rowTop(row);
            g.fill(left, y + 1, left + width, y + ROW - 1, rowColor(row));
            drawRow(g, row, left, y, width);
        }
        if (rowCount() == 0) {
            g.drawCenteredString(font, Component.translatableWithFallback("gui.dmzzero.list.no_match", "Nothing matches \"%s\".", query.trim()),
                    this.width / 2, TOP + 10, MUTED);
        }
        if (maxScroll() > 0) {
            g.drawCenteredString(font, Component.translatableWithFallback("gui.dmzzero.list.scroll", "%s to %s of %s. Scroll or press Page Down for more.",
                    scroll + 1, lastShown(), rowCount()), this.width / 2, height - 38, MUTED);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

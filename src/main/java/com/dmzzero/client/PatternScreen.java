package com.dmzzero.client;

import com.dmzzero.WordSearch;
import com.dmzzero.network.PatternMenuS2C;
import com.dmzzero.network.PatternPickC2S;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.pattern.PatternPicks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

// the clothing pattern wish: every pattern with its picture, a search box and a Take button each. the server counts the
// picks and gives the pattern, so a take shows here when its answer comes back
public final class PatternScreen extends SearchListScreen {
    private static final int BUTTON_W = 56;
    private static final int BUTTON_H = 18;
    private static final int TEXT_X = 26;
    private static final int ROW_EVEN = 0xE0101010;
    private static final int ROW_ODD = 0xE01C1C1C;
    // longer than the server's own wait between takes
    private static final int GAP_TICKS = 5;
    // a lost answer doesn't lock the buttons for good
    private static final int ANSWER_TICKS = 40;

    private int picks;
    private Component news = Component.empty();
    private List<Item> rows = List.of();
    private final List<Button> takes = new ArrayList<>();
    private int waiting;

    private PatternScreen(int picks) {
        super(Component.translatableWithFallback("gui.dmzzero.pattern.title", "Clothing Patterns"));
        this.picks = picks;
        find("");
    }

    /** Opens the menu when the server asks to, and shows a take's answer when it's already open. */
    public static void show(PatternMenuS2C menu) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof PatternScreen open) open.answer(menu);
        else if (menu.open()) mc.setScreen(new PatternScreen(menu.picks()));
    }

    private void answer(PatternMenuS2C menu) {
        picks = menu.picks();
        news = menu.news();
        waiting = Math.min(waiting, GAP_TICKS);
        if (picks <= 0) onClose();
    }

    @Override
    protected Component searchHint() {
        return Component.translatableWithFallback("gui.dmzzero.pattern.search_hint", "Search by name");
    }

    @Override
    protected Component headline() {
        return Component.translatableWithFallback("gui.dmzzero.pattern.left", "Picks left: %s", picks);
    }

    @Override
    protected void find(String query) {
        WordSearch search = WordSearch.of(query);
        rows = PatternPicks.patterns().stream().filter(item -> search.matches(item.getDescription().getString())).toList();
    }

    @Override
    protected int rowCount() {
        return rows.size();
    }

    @Override
    protected void init() {
        takes.clear();
        super.init();
    }

    @Override
    protected Button rowButton(int row, int right, int y) {
        Item item = rows.get(row);
        // every row's button says Take, so the narrator also names what
        Button take = Button.builder(Component.translatableWithFallback("gui.dmzzero.pattern.take", "Take"), b -> take(item))
                .createNarration(plain -> Component.translatableWithFallback("gui.dmzzero.pattern.take_what", "Take %s", item.getDescription()))
                .bounds(right - BUTTON_W - 4, y + (ROW - BUTTON_H) / 2, BUTTON_W, BUTTON_H).build();
        take.active = waiting == 0;
        takes.add(take);
        return take;
    }

    private void take(Item item) {
        ZeroNetwork.CHANNEL.sendToServer(new PatternPickC2S(ForgeRegistries.ITEMS.getKey(item)));
        waiting = ANSWER_TICKS;
        takes.forEach(b -> b.active = false);
    }

    @Override
    public void tick() {
        super.tick();
        if (waiting > 0 && --waiting == 0) takes.forEach(b -> b.active = true);
    }

    // the wish and every take write to chat, which would show through the list's usual rows
    @Override
    protected int rowColor(int row) {
        return row % 2 == 0 ? ROW_EVEN : ROW_ODD;
    }

    @Override
    protected void drawContents(GuiGraphics g) {
        super.drawContents(g);
        String text = fit(news.getString(), listWidth() - font.width(headline()) - 12);
        g.drawString(font, text, left() + listWidth() - font.width(text), 26, MUTED);
    }

    @Override
    protected void drawRow(GuiGraphics g, int row, int left, int y, int width) {
        Item item = rows.get(row);
        g.renderItem(new ItemStack(item), left + 4, y + 4);
        g.drawString(font, fit(item.getDescription().getString(), width - TEXT_X - BUTTON_W - 10), left + TEXT_X, y + 8, WHITE);
    }

    // a name cut short shows whole in the item's own tooltip
    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int row = rowAt(mouseX, mouseY);
        boolean onButton = mouseX >= left() + listWidth() - BUTTON_W - 4;
        if (row >= 0 && !onButton) g.renderTooltip(font, new ItemStack(rows.get(row)), mouseX, mouseY);
    }

    /** For the autotest: types {@code query} (null leaves it) and says what the menu shows. */
    public static String probe(String query) {
        if (!(Minecraft.getInstance().screen instanceof PatternScreen open) || open.searchBox() == null) return "no menu";
        if (query != null) open.searchBox().setValue(query);
        return "picks=" + open.picks + " rows=" + open.rows.size() + " search=" + open.searchBox().isFocused() + " ready=" + (open.waiting == 0)
                + " news=" + open.news.getString() + " first=" + (open.rows.isEmpty() ? "" : open.rows.get(0).getDescription().getString());
    }
}

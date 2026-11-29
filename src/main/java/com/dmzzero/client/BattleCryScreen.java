package com.dmzzero.client;

import com.dmzzero.ZeroConfig;
import com.dmzzero.callout.BattleCryMath;
import com.dmzzero.callout.CalloutMath;
import com.dragonminez.client.util.PanelSkin;
import com.dragonminez.client.util.TextUtil;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.StrikeAttackData;
import com.dragonminez.common.stats.techniques.TechniqueData;
import com.dragonminez.common.stats.techniques.Techniques;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// what you shout for each of your techniques, one box per technique, in dragonminez's menu pieces like the settings screen.
// Done and Escape both keep what you typed, and only the rows you changed go to the server
public final class BattleCryScreen extends Screen {
    private static final ResourceLocation MENU_BIG = new ResourceLocation("dragonminez", "textures/gui/menu/menubig.png");
    private static final int ROW = 26;
    private static final int RESET_W = 34;
    private static final int DONE_W = 120;
    private static final int LINE = 10;
    private static final int PREVIEW_LINES = 2;
    private static final int GOLD = 0xFFD700;
    private static final int CYAN = 0x7CFDD6;
    private static final int WHITE = 0xFFFFFF;
    private static final int MUTED = 0xA8A8A8;
    private static final int BAD = 0xFF9090;
    // on dmz's light green hovered button, where white can't be read
    private static final int LIT_TEXT = 0x06240A;
    private static final int ROW_HOVER = 0x16FFFFFF;
    private static final int RULE = 0x60FFD700;
    private static final int BOX = 0x90000000;
    private static final int BOX_EDGE = 0x70FFFFFF;
    private static final int FOCUS = 0xE0FFD700;

    private enum State { NO_SERVER, OFF, LOADING, NO_CHARACTER, NO_TECHNIQUES, READY }

    private record Technique(String id, String name, Component type, int slot, boolean strike) {
    }

    // what's in the boxes that were typed in, kept through a search and a resize
    private final Map<String, String> typed = new HashMap<>();
    private State state = State.LOADING;
    private List<Technique> techniques = List.of();
    private String query = "";
    private EditBox search;
    private CryList list;
    private Technique previewed;
    private int panelX, panelY, panelW, panelH, previewY;

    public BattleCryScreen() {
        super(Component.translatableWithFallback("gui.dmzzero.cries.title", "Battle cries"));
    }

    @Override
    protected void init() {
        State before = state;
        state = currentState();
        techniques = state == State.READY ? techniques(minecraft) : List.of();
        panelW = Math.min(width - 16, 460);
        panelX = (width - panelW) / 2;
        panelY = 6;
        int doneY = height - 24;
        panelH = Math.max(120, doneY - 6 - panelY);
        search = null;
        list = null;
        if (state == State.READY) initList(before != State.READY);
        addRenderableWidget(new PanelButton(width / 2 - DONE_W / 2, doneY, DONE_W, 18, CommonComponents.GUI_DONE, b -> onClose(), CommonComponents.GUI_DONE));
    }

    // added top to bottom, so Tab follows the layout
    private void initList(boolean first) {
        search = new EditBox(font, panelX + 16, panelY + 37, panelW - 32, LINE, Component.translatableWithFallback("gui.dmzzero.cries.search", "Search"));
        search.setBordered(false);
        search.setMaxLength(64);
        search.setTextColor(WHITE);
        search.setHint(hint(Component.translatableWithFallback("gui.dmzzero.cries.search_hint", "Search your techniques").getString(), panelW - 32));
        search.setValue(query);
        search.setResponder(text -> {
            query = text;
            list.show(matching());
        });
        addRenderableWidget(search);
        int top = panelY + 52;
        previewY = panelY + panelH - 12 - LINE * (PREVIEW_LINES + 1);
        list = new CryList(minecraft, panelX + 5, panelW - 10, top, previewY - 5);
        list.show(matching());
        addRenderableWidget(list);
        if (first) setInitialFocus(search);
    }

    private State currentState() {
        if (!ClientBattleCries.reachable()) return State.NO_SERVER;
        if (!ZeroConfig.read(ZeroConfig.SERVER.battleCries, true)) return State.OFF;
        StatsData data = minecraft.player == null ? null : StatsProvider.get(StatsCapability.INSTANCE, minecraft.player).orElse(null);
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return State.NO_CHARACTER;
        if (!ClientBattleCries.known()) return State.LOADING;
        for (TechniqueData t : data.getTechniques().getUnlockedTechniques().values()) if (callsOut(t)) return State.READY;
        return State.NO_TECHNIQUES;
    }

    // evasions and the revive technique have no projectile and no fire event, so nothing calls them out
    private static boolean callsOut(TechniqueData t) {
        return t != null && BattleCryMath.validId(t.getId()) && (t instanceof KiAttackData || t instanceof StrikeAttackData);
    }

    private static List<Technique> techniques(Minecraft mc) {
        Techniques all = StatsProvider.get(StatsCapability.INSTANCE, mc.player).map(StatsData::getTechniques).orElse(null);
        if (all == null) return List.of();
        List<String> slots = Arrays.asList(all.getEquippedSlots().clone());
        List<Technique> out = new ArrayList<>();
        for (TechniqueData t : all.getUnlockedTechniques().values()) {
            if (!callsOut(t)) continue;
            String name = CalloutMath.clean(Callouts.readable(t.getName(), t.getId()));
            out.add(new Technique(t.getId(), name == null ? t.getId() : name, type(t), slots.indexOf(t.getId()), t instanceof StrikeAttackData));
        }
        return BattleCryMath.ordered(out, Technique::slot, Technique::name, Technique::id);
    }

    // dmz's own names for the kinds of technique
    private static Component type(TechniqueData t) {
        if (t instanceof StrikeAttackData) return Component.translatableWithFallback("technique.type.strike", "Strike");
        KiAttackData.KiType kind = ((KiAttackData) t).getKiType();
        if (kind == null) return Component.empty();
        String name = kind.name().toLowerCase(Locale.ROOT);
        return Component.translatableWithFallback("technique.type." + name, name.replace('_', ' '));
    }

    private List<Technique> matching() {
        String q = query.toLowerCase(Locale.ROOT).trim();
        if (q.isEmpty()) return techniques;
        return techniques.stream().filter(t -> (t.name() + "\n" + t.type().getString() + "\n" + text(t)).toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    private String text(Technique t) {
        String now = typed.get(t.id());
        return now == null ? ClientBattleCries.cry(t.id()) : now;
    }

    private static boolean valid(String text) {
        String clean = BattleCryMath.clean(text);
        return clean == null || BattleCryMath.shoutable(clean);
    }

    private Component stateText() {
        return switch (state) {
            case NO_SERVER -> Component.translatableWithFallback("gui.dmzzero.cries.no_server", "This server doesn't have DMZ Zero, so it can't keep battle cries.");
            case OFF -> Component.translatableWithFallback("gui.dmzzero.cries.off", "Battle cries are turned off on this server.");
            case LOADING -> Component.translatableWithFallback("gui.dmzzero.cries.loading", "Getting your battle cries from the server...");
            case NO_CHARACTER -> Component.translatableWithFallback("gui.dmzzero.cries.no_character", "Make your DragonMineZ character first, then write what they shout.");
            case NO_TECHNIQUES -> Component.translatableWithFallback("gui.dmzzero.cries.no_techniques",
                    "You have no ki attack or strike yet. Learn one from a master, or make one in DragonMineZ's Skills menu.");
            case READY -> Component.empty();
        };
    }

    @Override
    public Component getNarrationMessage() {
        return state == State.READY ? title : CommonComponents.joinForNarration(title, stateText());
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        renderBackground(g);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        PanelSkin.PANEL.draw(g, panelX, panelY, panelW, panelH);
        g.blit(MENU_BIG, width / 2 - 53, panelY + 10, 142, 22, 107, 21);
        TextUtil.drawCenteredStringWithBorder(g, font, title.copy().withStyle(ChatFormatting.BOLD), width / 2, panelY + 17, GOLD);
        if (state == State.READY) {
            PanelSkin.FIELD.draw(g, panelX + 12, panelY + 34, panelW - 24, 14);
            if (search.isFocused()) g.renderOutline(panelX + 11, panelY + 33, panelW - 22, 16, FOCUS);
        } else {
            int y = panelY + 60;
            for (FormattedCharSequence line : font.split(stateText(), panelW - 40)) {
                g.drawCenteredString(font, line, width / 2, y, WHITE);
                y += LINE + 2;
            }
        }
        super.render(g, mx, my, partial);
        if (state != State.READY) return;
        if (list.children().isEmpty()) {
            g.drawCenteredString(font, fit(Component.translatableWithFallback("gui.dmzzero.cries.no_match", "No technique matches \"%s\".", query.trim()).getString(), panelW - 30),
                    width / 2, panelY + 64, MUTED);
        }
        renderPreview(g);
    }

    private void renderPreview(GuiGraphics g) {
        int x = panelX + 14, w = panelW - 28, y = previewY;
        g.fill(x, y - 4, x + w, y - 3, RULE);
        Technique t = previewed();
        if (t == null) return;
        g.drawString(font, fit(Component.translatableWithFallback("gui.dmzzero.cries.preview", "You shout for %s:", t.name()).getString(), w), x, y, CYAN);
        Component note = note(t);
        List<FormattedCharSequence> lines = font.split(note != null ? note : Component.literal(String.valueOf(preview(t))), w);
        int color = note == null ? WHITE : valid(text(t)) ? MUTED : BAD;
        for (int i = 0; i < Math.min(PREVIEW_LINES, lines.size()); i++) g.drawString(font, lines.get(i), x, y + LINE * (i + 1), color);
    }

    // the technique typed in last, or the first one listed
    private Technique previewed() {
        if (previewed != null) return previewed;
        return techniques.isEmpty() ? null : techniques.get(0);
    }

    private String preview(Technique t) {
        String cry = BattleCryMath.clean(text(t));
        return BattleCryMath.preview(cry == null ? t.name() : cry, t.strike(), Callouts.stackName(minecraft.player), ZeroConfig.CLIENT.chant.get());
    }

    // why nobody will see this one, if so
    private Component note(Technique t) {
        if (!valid(text(t))) return Component.translatableWithFallback("gui.dmzzero.cries.bad", "That's one of the game's own text names. Write it in words.");
        if (t.strike()) {
            return ZeroConfig.read(ZeroConfig.SERVER.strikeNames, true) ? null : Component.translatableWithFallback("gui.dmzzero.cries.hidden_strike",
                    "This server doesn't show strike names, so nobody sees it.");
        }
        return ZeroConfig.read(ZeroConfig.SERVER.techniqueNames, true) ? null : Component.translatableWithFallback("gui.dmzzero.cries.hidden_ki",
                "This server doesn't show ki attack names, so nobody sees it.");
    }

    private String fit(String s, int w) {
        if (font.width(s) <= w) return s;
        return font.plainSubstrByWidth(s, Math.max(0, w - font.width("..."))) + "...";
    }

    private Component hint(String text, int w) {
        return Component.literal(fit(text, w)).withStyle(Style.EMPTY.withColor(MUTED));
    }

    @Override
    public void tick() {
        // the character, the server's settings or the cries themselves can arrive while it's open
        if (currentState() != state) {
            rebuildWidgets();
            return;
        }
        if (state != State.READY) return;
        search.tick();
        list.children().forEach(row -> row.box.tick());
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        // Enter in a box goes on to the next one
        boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
        return super.keyPressed(enter && !(deepestFocus() instanceof Button) ? GLFW.GLFW_KEY_DOWN : key, scan, mods);
    }

    private GuiEventListener deepestFocus() {
        if (list == null || getFocused() != list || list.getFocused() == null) return getFocused();
        return list.getFocused().getFocused();
    }

    // a click from the list to the search box or Done would leave its box looking focused
    @Override
    public void setFocused(@Nullable GuiEventListener listener) {
        super.setFocused(listener);
        if (list != null && listener != list) list.unfocus();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // Done, Escape and anything else that closes the screen
    @Override
    public void removed() {
        List<BattleCryMath.Change> changes = new ArrayList<>();
        typed.forEach((id, text) -> {
            String clean = BattleCryMath.clean(text);
            String cry = clean == null ? "" : clean;
            if (valid(text) && !cry.equals(ClientBattleCries.cry(id))) changes.add(new BattleCryMath.Change(id, cry));
        });
        ClientBattleCries.send(changes);
    }

    private final class CryList extends ContainerObjectSelectionList<Row> {
        CryList(Minecraft mc, int left, int width, int top, int bottom) {
            super(mc, width, bottom - top, top, bottom, ROW);
            setLeftPos(left);
            setRenderBackground(false);
            setRenderTopAndBottom(false);
        }

        void show(List<Technique> shown) {
            unfocus();
            replaceEntries(rows(shown));
            setScrollAmount(0);
        }

        private Collection<Row> rows(List<Technique> shown) {
            return shown.stream().map(t -> new Row(t, getRowWidth() - 4)).toList();
        }

        void unfocus() {
            if (getFocused() != null) getFocused().setFocused(null);
            setFocused(null);
        }

        @Override
        public int getRowWidth() {
            return width - 22;
        }

        @Override
        protected int getScrollbarPosition() {
            return x1 - 8;
        }
    }

    private final class Row extends ContainerObjectSelectionList.Entry<Row> {
        private final Technique technique;
        private final EditBox box;
        private final Button reset;
        private final int boxW;

        Row(Technique technique, int width) {
            this.technique = technique;
            boxW = Mth.clamp(width - RESET_W - 4 - 104, 110, 200);
            box = new EditBox(font, 0, 0, boxW - 8, LINE, Component.translatableWithFallback("gui.dmzzero.cries.box", "Battle cry for %s", technique.name()));
            box.setBordered(false);
            box.setMaxLength(BattleCryMath.MAX_LENGTH);
            box.setHint(hint(technique.name(), boxW - 8));
            box.setValue(text(technique));
            box.moveCursorToStart();
            box.setResponder(this::changed);
            reset = new PanelButton(0, 0, RESET_W, 14, Component.translatableWithFallback("gui.dmzzero.cries.reset", "Reset"), b -> clear(),
                    Component.translatableWithFallback("gui.dmzzero.cries.reset_who", "Reset the battle cry for %s", technique.name()));
            style();
        }

        private void changed(String text) {
            typed.put(technique.id(), text);
            previewed = technique;
            style();
        }

        private void style() {
            box.setTextColor(valid(box.getValue()) ? WHITE : BAD);
            reset.visible = !box.getValue().isEmpty();
        }

        // the button goes away with the cry, so the focus moves to the box it emptied
        private void clear() {
            box.setValue("");
            setFocused(box);
        }

        @Override
        public void render(GuiGraphics g, int index, int top, int left, int width, int height, int mx, int my, boolean hovered, float partial) {
            int right = left + width - 4;
            if (hovered) g.fill(left - 2, top - 1, right + 2, top + height + 1, ROW_HOVER);
            int boxX = right - RESET_W - 4 - boxW, boxY = top + (height - 16) / 2;
            int nameW = boxX - left - 6;
            g.drawString(font, fit(technique.name(), nameW), left + 2, top + 2, WHITE);
            Component kind = technique.slot() < 0 ? technique.type()
                    : Component.translatableWithFallback("gui.dmzzero.cries.slot", "%s, slot %s", technique.type(), technique.slot() + 1);
            g.drawString(font, fit(kind.getString(), nameW), left + 2, top + 12, MUTED);
            g.fill(boxX, boxY, boxX + boxW, boxY + 16, BOX);
            g.renderOutline(boxX, boxY, boxW, 16, box.isFocused() ? FOCUS : BOX_EDGE);
            box.setX(boxX + 4);
            box.setY(boxY + 4);
            box.render(g, mx, my, partial);
            reset.setX(right - RESET_W);
            reset.setY(boxY + 1);
            reset.render(g, mx, my, partial);
        }

        // the whole row but the reset button is the box's
        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            // a click on Reset hides the button it would have left focused
            if (!super.mouseClicked(mx, my, button) || !reset.visible) {
                setFocused(box);
                box.moveCursorToEnd();
            }
            return true;
        }

        @Override
        public void setFocused(@Nullable GuiEventListener child) {
            super.setFocused(child);
            if (child != null) previewed = technique;
            // a long cry shows its start until it's typed in; a click has already put the cursor where it landed
            if (child != box) box.moveCursorToStart();
            else if (minecraft.getLastInputType().isKeyboard()) box.moveCursorToEnd();
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(box, reset);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(box, reset);
        }
    }

    // dmz's button, with a focus outline and text that can be read on its hovered color too
    private static final class PanelButton extends Button {
        PanelButton(int x, int y, int w, int h, Component text, OnPress press, Component narration) {
            super(x, y, w, h, text, press, plain -> Component.translatable("gui.narrate.button", narration));
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            (isHoveredOrFocused() ? PanelSkin.BUTTON_HOVER : PanelSkin.BUTTON).draw(g, getX(), getY(), getWidth(), getHeight());
            if (isFocused()) g.renderOutline(getX() - 1, getY() - 1, getWidth() + 2, getHeight() + 2, FOCUS);
            var font = Minecraft.getInstance().font;
            g.drawString(font, getMessage(), getX() + (getWidth() - font.width(getMessage())) / 2, getY() + (getHeight() - 8) / 2,
                    isHoveredOrFocused() ? LIT_TEXT : WHITE, false);
        }
    }

    // for the dev autotest

    private static BattleCryScreen open() {
        return Minecraft.getInstance().screen instanceof BattleCryScreen s ? s : null;
    }

    /** What the open screen is showing: its state's name, or "closed". */
    static String showing() {
        BattleCryScreen s = open();
        return s == null ? "closed" : s.state.name();
    }

    /** The listed technique ids, top to bottom. */
    static List<String> listed() {
        BattleCryScreen s = open();
        return s == null || s.list == null ? List.of() : s.list.children().stream().map(row -> row.technique.id()).toList();
    }

    /** A point on a technique's Reset button, or null when it has none now. */
    static int[] resetOf(String id) {
        BattleCryScreen s = open();
        if (s == null || s.list == null) return null;
        for (Row row : s.list.children()) {
            if (row.technique.id().equals(id) && row.reset.visible) return new int[]{row.reset.getX() + RESET_W / 2, row.reset.getY() + 7};
        }
        return null;
    }

    static String previewText() {
        BattleCryScreen s = open();
        return s == null || s.state != State.READY || s.previewed() == null ? "" : String.valueOf(s.preview(s.previewed()));
    }
}

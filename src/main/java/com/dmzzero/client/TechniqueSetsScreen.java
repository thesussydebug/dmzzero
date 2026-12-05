package com.dmzzero.client;

import com.dmzzero.ZeroConfig;
import com.dmzzero.technique.TechniqueSetMath;
import com.dmzzero.technique.TechniqueSets;
import com.dragonminez.client.util.PanelSkin;
import com.dragonminez.client.util.TextUtil;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.TechniqueData;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.brigadier.StringReader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

public final class TechniqueSetsScreen extends Screen {
    private static final ResourceLocation MENU_BIG = new ResourceLocation("dragonminez", "textures/gui/menu/menubig.png");
    private static final int ROW = 24;
    private static final int LINE = 10;
    private static final int BUTTON_H = 14;
    private static final int NAME_W = 96;
    private static final int GAP = 4;
    private static final int DONE_W = 120;
    private static final int GOLD = 0xFFD700;
    private static final int WHITE = 0xFFFFFF;
    private static final int MUTED = 0xA8A8A8;
    private static final int BAD = 0xFF9090;
    private static final int ROW_HOVER = 0x16FFFFFF;
    private static final int RULE = 0x60FFD700;
    private static final int BOX = 0x90000000;
    private static final int BOX_EDGE = 0x70FFFFFF;
    private static final int FOCUS = 0xE0FFD700;
    private static final int ANSWER_TICKS = 40;
    private static final int GAP_TICKS = 5;
    private static final int SURE_TICKS = 60;

    private enum State { NO_SERVER, OFF, LOADING, NO_CHARACTER, READY }

    private final Screen parent;
    private final Map<String, String> typed = new HashMap<>();
    private State state = State.LOADING;
    private String newName = "";
    private Component news = Component.empty();
    private TechniqueSets.Action sent;
    private int waiting;
    private String sure;
    private int sureTicks;
    private EditBox nameBox;
    private PanelButton save;
    private SetList list;
    private int panelX, panelY, panelW, panelH;

    public TechniqueSetsScreen(Screen parent) {
        super(title());
        this.parent = parent;
    }

    public static Component title() {
        return text("title", "Technique Sets");
    }

    public static boolean inMenu() {
        return ClientTechniqueSets.reachable() && ZeroConfig.read(ZeroConfig.SERVER.techniqueSets, false);
    }

    static void answered(Component answer) {
        if (Minecraft.getInstance().screen instanceof TechniqueSetsScreen open) open.answer(answer);
    }

    private void answer(Component answer) {
        if (!answer.getString().isEmpty()) news = answer;
        List<String> names = ClientTechniqueSets.names();
        typed.keySet().retainAll(names);
        if (sent == TechniqueSets.Action.SAVE && exists(newName)) newName = "";
        sent = null;
        waiting = Math.min(waiting, GAP_TICKS);
        rebuildWidgets();
    }

    private static Component text(String key, String english, Object... args) {
        return Component.translatableWithFallback("gui.dmzzero.sets." + key, english, args);
    }

    @Override
    protected void init() {
        state = currentState();
        panelW = Math.min(width - 16, 420);
        panelX = (width - panelW) / 2;
        panelY = 6;
        int doneY = height - 24;
        panelH = Math.max(150, doneY - 6 - panelY);
        double scroll = list == null ? 0 : list.getScrollAmount();
        nameBox = null;
        save = null;
        list = null;
        if (state == State.READY) initSets(scroll);
        addRenderableWidget(new PanelButton(width / 2 - DONE_W / 2, doneY, DONE_W, 18, CommonComponents.GUI_DONE, b -> onClose(), CommonComponents.GUI_DONE));
    }

    private void initSets(double scroll) {
        Component saveText = text("save", "Save");
        int saveW = font.width(saveText) + 16;
        nameBox = new EditBox(font, panelX + 16, panelY + 37, fieldWidth(saveW) - 8, LINE, text("new", "New set name"));
        nameBox.setBordered(false);
        nameBox.setMaxLength(TechniqueSetMath.MAX_NAME);
        nameBox.setFilter(TechniqueSetsScreen::typable);
        nameBox.setHint(Component.literal(fit(text("new_hint", "Name the techniques in your slots now").getString(), fieldWidth(saveW) - 8))
                .withStyle(Style.EMPTY.withColor(MUTED)));
        nameBox.setValue(newName);
        nameBox.setResponder(value -> {
            newName = value;
            refreshButtons();
        });
        addRenderableWidget(nameBox);
        save = addRenderableWidget(new PanelButton(panelX + panelW - 12 - saveW, panelY + 34, saveW, BUTTON_H, saveText, b -> save(), saveText));
        list = new SetList(minecraft, panelX + 5, panelW - 10, panelY + 54, statusY() - 6);
        List<Row> rows = new ArrayList<>();
        for (String name : ClientTechniqueSets.names()) rows.add(new Row(name, ClientTechniqueSets.slots(name)));
        list.show(rows);
        list.setScrollAmount(scroll);
        addRenderableWidget(list);
        refreshButtons();
    }

    private int fieldWidth(int saveW) {
        return panelW - 24 - saveW - GAP;
    }

    private int statusY() {
        return panelY + panelH - 18;
    }

    private State currentState() {
        if (!ClientTechniqueSets.reachable()) return State.NO_SERVER;
        if (!ZeroConfig.read(ZeroConfig.SERVER.techniqueSets, true)) return State.OFF;
        StatsData data = ClientTechniqueSets.stats();
        if (data == null || !data.getStatus().isHasCreatedCharacter()) return State.NO_CHARACTER;
        if (!ClientTechniqueSets.known()) return State.LOADING;
        return State.READY;
    }

    private Component stateText() {
        return switch (state) {
            case NO_SERVER -> text("no_server", "This server doesn't have DMZ Zero, so it can't keep technique sets.");
            case OFF -> text("off", "Technique sets are turned off on this server.");
            case LOADING -> text("loading", "Getting your technique sets from the server...");
            case NO_CHARACTER -> text("no_character", "Make your DragonMineZ character first.");
            case READY -> Component.empty();
        };
    }

    private static boolean typable(String value) {
        for (int i = 0; i < value.length(); i++) if (!StringReader.isAllowedInUnquotedString(value.charAt(i))) return false;
        return true;
    }

    private static boolean exists(String name) {
        return ClientTechniqueSets.slots(name) != null;
    }

    private static int maxSets() {
        return ZeroConfig.read(ZeroConfig.SERVER.techniqueSetMax, 4);
    }

    private void send(TechniqueSets.Action action, String name, String to) {
        ClientTechniqueSets.send(action, name, to);
        sent = action;
        sure = null;
        waiting = ANSWER_TICKS;
        refreshButtons();
    }

    private void save() {
        send(TechniqueSets.Action.SAVE, newName, "");
    }

    private void refreshButtons() {
        if (state != State.READY) return;
        boolean free = waiting == 0;
        save.active = free && TechniqueSetMath.validName(newName) && (exists(newName) || ClientTechniqueSets.names().size() < maxSets());
        String inSlots = ClientTechniqueSets.inSlots();
        for (Row row : list.children()) row.refresh(free, row.set.equals(inSlots));
    }

    @Override
    public void tick() {
        if (currentState() != state) {
            rebuildWidgets();
            return;
        }
        if (state != State.READY) return;
        if (waiting > 0) waiting--;
        if (sureTicks > 0 && --sureTicks == 0) sure = null;
        nameBox.tick();
        list.children().forEach(row -> row.box.tick());
        refreshButtons();
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (state == State.READY && (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER)) {
            refreshButtons();
            GuiEventListener focus = deepestFocus();
            if (focus == nameBox) {
                if (save.active) save.onPress();
                return true;
            }
            for (Row row : list.children()) {
                if (focus != row.box) continue;
                if (row.rename.active) row.rename.onPress();
                return true;
            }
        }
        return super.keyPressed(key, scan, mods);
    }

    private GuiEventListener deepestFocus() {
        if (list == null || getFocused() != list || list.getFocused() == null) return getFocused();
        return list.getFocused().getFocused();
    }

    @Override
    public void setFocused(@Nullable GuiEventListener listener) {
        super.setFocused(listener);
        if (list != null && listener != list) list.unfocus();
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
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
            int fieldW = fieldWidth(save.getWidth());
            PanelSkin.FIELD.draw(g, panelX + 12, panelY + 34, fieldW, BUTTON_H);
            if (nameBox.isFocused()) g.renderOutline(panelX + 11, panelY + 33, fieldW + 2, BUTTON_H + 2, FOCUS);
        } else {
            centered(g, stateText(), panelY + 60, WHITE);
        }
        super.render(g, mx, my, partial);
        if (state != State.READY) return;
        if (list.children().isEmpty()) {
            centered(g, text("none", "No sets yet. Equip techniques in the Skills menu, type a name above and press Save."), panelY + 66, MUTED);
        }
        renderStatus(g);
        Row hovered = list.at(mx, my);
        if (hovered != null && !hovered.overWidget(mx, my)) g.renderComponentTooltip(font, hovered.tooltip, mx, my);
    }

    private void centered(GuiGraphics g, Component message, int top, int color) {
        int y = top;
        for (FormattedCharSequence line : font.split(message, panelW - 40)) {
            g.drawCenteredString(font, line, width / 2, y, color);
            y += LINE + 2;
        }
    }

    private void renderStatus(GuiGraphics g) {
        int x = panelX + 14, w = panelW - 28, y = statusY();
        g.fill(x, y - 4, x + w, y - 3, RULE);
        Component count = text("count", "%s of %s sets", ClientTechniqueSets.names().size(), maxSets());
        int countW = font.width(count);
        g.drawString(font, count, x + w - countW, y, MUTED);
        TextColor color = news.getStyle().getColor();
        g.drawString(font, fit(news.getString(), w - countW - 8), x, y, color == null ? MUTED : color.getValue());
    }

    private String fit(String s, int w) {
        if (font.width(s) <= w) return s;
        return font.plainSubstrByWidth(s, Math.max(0, w - font.width("..."))) + "...";
    }

    private static String techniqueName(StatsData data, String id) {
        TechniqueData technique = data == null ? null : data.getTechniques().getUnlockedTechniques().get(id);
        String name = Callouts.readable(technique == null ? null : technique.getName(), id);
        return name == null ? id : name;
    }

    private final class SetList extends ContainerObjectSelectionList<Row> {
        SetList(Minecraft mc, int left, int width, int top, int bottom) {
            super(mc, width, bottom - top, top, bottom, ROW);
            setLeftPos(left);
            setRenderBackground(false);
            setRenderTopAndBottom(false);
        }

        void show(List<Row> rows) {
            replaceEntries(rows);
        }

        @Nullable
        Row at(double x, double y) {
            return isMouseOver(x, y) ? getEntryAtPosition(x, y) : null;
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
        private final String set;
        private final String techniques;
        private final List<Component> tooltip = new ArrayList<>();
        private final EditBox box;
        private final PanelButton use;
        private final PanelButton rename;
        private final PanelButton delete;
        private final Component useText = text("use", "Use");
        private final Component inUseText = text("in_use", "In use");
        private final Component deleteText = text("delete", "Delete");
        private final Component sureText = text("sure", "Sure?");
        private boolean inSlots;

        Row(String set, String[] slots) {
            this.set = set;
            StatsData data = ClientTechniqueSets.stats();
            StringJoiner names = new StringJoiner(", ");
            tooltip.add(Component.literal(set).withStyle(ChatFormatting.GOLD));
            for (int i = 0; i < slots.length; i++) {
                String name = slots[i].isEmpty() ? text("empty_slot", "empty").getString() : techniqueName(data, slots[i]);
                if (!slots[i].isEmpty()) names.add(name);
                tooltip.add(text("slot", "Slot %s: %s", i + 1, name));
            }
            tooltip.add(text("rename_hint", "Click the name to rename it.").copy().withStyle(ChatFormatting.GRAY));
            techniques = names.toString();
            box = new EditBox(font, 0, 0, NAME_W - 8, LINE, text("box", "Name of %s", set));
            box.setBordered(false);
            box.setMaxLength(TechniqueSetMath.MAX_NAME);
            box.setFilter(TechniqueSetsScreen::typable);
            box.setValue(typed.getOrDefault(set, set));
            box.moveCursorToStart();
            box.setResponder(value -> {
                typed.put(set, value);
                refreshButtons();
            });
            use = button(Math.max(font.width(useText), font.width(inUseText)), useText, () -> send(TechniqueSets.Action.USE, set, ""),
                    text("use_what", "Use %s", set));
            Component renameText = text("rename", "Rename");
            rename = button(font.width(renameText), renameText, () -> send(TechniqueSets.Action.RENAME, set, box.getValue()),
                    text("rename_what", "Rename %s to the name typed", set));
            delete = button(Math.max(font.width(deleteText), font.width(sureText)), deleteText, this::delete,
                    text("delete_what", "Delete %s", set));
        }

        private PanelButton button(int textW, Component label, Runnable press, Component narration) {
            return new PanelButton(0, 0, textW + 12, BUTTON_H, label, b -> press.run(), narration);
        }

        private void delete() {
            if (set.equals(sure)) {
                send(TechniqueSets.Action.DELETE, set, "");
                return;
            }
            sure = set;
            sureTicks = SURE_TICKS;
            refreshButtons();
        }

        private boolean renamable() {
            String to = box.getValue();
            return TechniqueSetMath.validName(to) && !to.equals(set) && (to.equalsIgnoreCase(set) || !exists(to));
        }

        void refresh(boolean free, boolean inSlots) {
            this.inSlots = inSlots;
            use.setMessage(inSlots ? inUseText : useText);
            use.active = free && !inSlots;
            rename.active = free && renamable();
            delete.setMessage(set.equals(sure) ? sureText : deleteText);
            delete.active = free;
            String value = box.getValue();
            box.setTextColor(!TechniqueSetMath.validName(value) ? BAD : inSlots && value.equals(set) ? GOLD : WHITE);
        }

        boolean overWidget(double mx, double my) {
            return box.isMouseOver(mx, my) || use.isMouseOver(mx, my) || rename.isMouseOver(mx, my) || delete.isMouseOver(mx, my);
        }

        @Override
        public void render(GuiGraphics g, int index, int top, int left, int width, int height, int mx, int my, boolean hovered, float partial) {
            int right = left + width - 4;
            if (hovered) g.fill(left - 2, top - 1, right + 2, top + height + 1, ROW_HOVER);
            int buttonY = top + (height - BUTTON_H) / 2;
            place(delete, right - delete.getWidth(), buttonY);
            place(rename, delete.getX() - GAP - rename.getWidth(), buttonY);
            place(use, rename.getX() - GAP - use.getWidth(), buttonY);
            int boxX = left + 2, boxY = top + (height - 16) / 2;
            g.fill(boxX, boxY, boxX + NAME_W, boxY + 16, BOX);
            g.renderOutline(boxX, boxY, NAME_W, 16, box.isFocused() ? FOCUS : inSlots ? GOLD | 0xFF000000 : BOX_EDGE);
            box.setX(boxX + 4);
            box.setY(boxY + 4);
            box.render(g, mx, my, partial);
            int textX = boxX + NAME_W + 6;
            g.drawString(font, fit(techniques, use.getX() - 6 - textX), textX, top + (height - 8) / 2, MUTED);
            use.render(g, mx, my, partial);
            rename.render(g, mx, my, partial);
            delete.render(g, mx, my, partial);
        }

        private void place(AbstractWidget widget, int x, int y) {
            widget.setX(x);
            widget.setY(y);
        }

        @Override
        public boolean mouseClicked(double mx, double my, int button) {
            if (!super.mouseClicked(mx, my, button)) {
                setFocused(box);
                box.moveCursorToEnd();
            }
            return true;
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(box, use, rename, delete);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(box, use, rename, delete);
        }
    }

    private static TechniqueSetsScreen open() {
        return Minecraft.getInstance().screen instanceof TechniqueSetsScreen s ? s : null;
    }

    static String showing() {
        TechniqueSetsScreen s = open();
        return s == null ? "closed" : s.state.name();
    }

    static boolean ready() {
        TechniqueSetsScreen s = open();
        return s != null && s.waiting == 0;
    }

    static String newsText() {
        TechniqueSetsScreen s = open();
        return s == null ? "" : s.news.getString();
    }

    static EditBox nameBox() {
        TechniqueSetsScreen s = open();
        return s == null ? null : s.nameBox;
    }

    static EditBox rowBox(String set) {
        Row row = row(set);
        return row == null ? null : row.box;
    }

    static int[] buttonOf(String set, String which) {
        TechniqueSetsScreen s = open();
        if (s == null || s.save == null) return null;
        AbstractWidget button = "save".equals(which) ? s.save : null;
        Row row = row(set);
        if (row != null) button = switch (which) {
            case "use" -> row.use;
            case "rename" -> row.rename;
            case "delete" -> row.delete;
            default -> button;
        };
        return button == null || !button.active ? null : new int[]{button.getX() + button.getWidth() / 2, button.getY() + button.getHeight() / 2};
    }

    private static Row row(String set) {
        TechniqueSetsScreen s = open();
        if (s == null || s.list == null) return null;
        for (Row row : s.list.children()) if (row.set.equals(set)) return row;
        return null;
    }
}

package com.dmzzero.client;

import com.dmzzero.twin.TwinRules;
import com.dragonminez.client.gui.character.TechniqueDraft;
import com.dragonminez.common.stats.techniques.KiAttackData;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.stream.Stream;

public final class CombineRows {
    public static final int HEIGHT = 291;
    public static final int FIRST_Y = 245;
    public static final int SECOND_Y = 268;
    private static final NumberFormat COST = NumberFormat.getIntegerInstance(new Locale("es", "ES"));

    private final TechniqueDraft draft;
    private final CombineChoice choice;
    private final ArrowRow added;
    private final ArrowRow first;
    private final ArrowRow second;

    public CombineRows(TechniqueDraft draft, Runnable changed) {
        this.draft = draft;
        choice = of(draft);
        added = row("with", "Combine with", choice::nextAdded, changed);
        first = row("first", "First attack", choice::nextFirst, changed);
        second = row("second", "Second attack", choice::nextSecond, changed);
    }

    private static ArrowRow row(String key, String english, IntConsumer change, Runnable changed) {
        return new ArrowRow(text(key, english), direction -> {
            change.accept(direction);
            changed.run();
        });
    }

    public static CombineChoice of(TechniqueDraft draft) {
        return ((CombineChoice.Holder) draft).dmzzero$choice();
    }

    public static boolean offered() {
        return !CombinePicks.seconds("").isEmpty();
    }

    public List<ArrowRow> all() {
        return List.of(added, first, second);
    }

    public Stream<ArrowRow> upper() {
        return Stream.of(added, first);
    }

    public ArrowRow lower() {
        return second;
    }

    public void show() {
        added.show(adds());
        first.show(choice.combined());
        second.show(choice.combined());
    }

    private boolean adds() {
        return !choice.combined() && TwinRules.carries(draft.buildTechnique());
    }

    public void render(GuiGraphics g, Font font, int top) {
        if (choice.combined()) {
            first.render(g, font, top + FIRST_Y, value(choice.first()), ArrowRow.WHITE, null);
            second.render(g, font, top + SECOND_Y, value(choice.second()), ArrowRow.WHITE, null);
        } else if (adds()) {
            KiAttackData with = choice.addedTo(draft.buildTechnique());
            added.render(g, font, top + FIRST_Y, with == null ? text("none", "None") : value(with), with == null ? ArrowRow.MUTED : ArrowRow.WHITE,
                    with == null ? null : text("adds_tp", "+%s TP", number(TwinRules.price(with))));
        }
    }

    static Component value(KiAttackData attack) {
        return ArrowRow.dmzFont(Component.literal(CombinePicks.name(attack)));
    }

    static String number(double amount) {
        return COST.format(Math.floor(amount));
    }

    public static MutableComponent text(String key, String english, Object... args) {
        return ArrowRow.dmzFont(Component.translatableWithFallback("gui.dmzzero.combine." + key, english, args));
    }

    public static Component addedLine(TechniqueDraft draft) {
        KiAttackData made = draft.buildTechnique(), with = of(draft).addedTo(made);
        if (with == null) return null;
        return text("added", "Combined with %s: %s%% damage, +%s TP", value(with), CombinedStats.of(made).with(with).percent(), number(TwinRules.price(with)));
    }
}

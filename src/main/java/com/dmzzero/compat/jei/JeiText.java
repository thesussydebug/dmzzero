package com.dmzzero.compat.jei;

import com.dmzzero.garden.SenzuMath;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.Font;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class JeiText {
    static final int COLOR = 0x404040;
    static final Component MASTERS = Component.translatableWithFallback("jei.dmzzero.masters", "Masters");
    static final Component WISHES = Component.translatableWithFallback("jei.dmzzero.wishes", "Wishes");

    private JeiText() {
    }

    static Component cost(int tp) {
        return Component.translatableWithFallback("jei.dmzzero.masters.cost", "%s TP", tp);
    }

    static String number(int amount) {
        return String.format(Locale.ROOT, "%,d", amount);
    }

    static Component energy(int amount) {
        return Component.translatableWithFallback("jei.dmzzero.fuel.energy", "%s Star Energy", number(amount));
    }

    static Component burns(int ticks) {
        return Component.translatableWithFallback("jei.dmzzero.fuel.burns", "Burns for %s seconds",
                SenzuMath.plain((double) ticks / SharedConstants.TICKS_PER_SECOND));
    }

    static Component page(int number, int count) {
        return Component.translatableWithFallback("jei.dmzzero.masters.page", "Page %s of %s", number, count);
    }

    static MutableComponent plain(Component text) {
        return Component.literal(ChatFormatting.stripFormatting(text.getString()));
    }

    static List<FormattedCharSequence> wrap(Font font, List<Component> texts, int width, int maxLines) {
        List<FormattedText> lines = new ArrayList<>();
        for (Component text : texts) lines.addAll(font.getSplitter().splitLines(text, width, Style.EMPTY));
        if (lines.size() > maxLines) {
            FormattedText cut = font.substrByWidth(lines.get(maxLines - 1), width - font.width(CommonComponents.ELLIPSIS));
            lines = new ArrayList<>(lines.subList(0, maxLines - 1));
            lines.add(FormattedText.composite(cut, CommonComponents.ELLIPSIS));
        }
        return Language.getInstance().getVisualOrder(lines);
    }
}

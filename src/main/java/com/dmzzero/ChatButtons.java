package com.dmzzero;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class ChatButtons {
    private ChatButtons() {
    }

    public static MutableComponent bold(String text, ChatFormatting color, String command, Component hover) {
        return Component.literal(text).withStyle(runs(Style.EMPTY.withColor(color).withBold(true), command, hover));
    }

    public static MutableComponent bold(Component text, ChatFormatting color, String command, Component hover) {
        return text.copy().withStyle(runs(Style.EMPTY.withColor(color).withBold(true), command, hover));
    }

    public static MutableComponent plain(String text, ChatFormatting color, String command, Component hover) {
        return plain(Component.literal(text), color, command, hover);
    }

    public static MutableComponent plain(Component text, ChatFormatting color, String command, Component hover) {
        return text.copy().withStyle(runs(Style.EMPTY.withColor(color), command, hover));
    }

    private static Style runs(Style look, String command, Component hover) {
        return look.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover));
    }
}

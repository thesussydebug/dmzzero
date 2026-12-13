package com.dmzzero.heal;

import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroWishes;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.wishes.CommandWish;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class HealWish {
    public static final String NAME = "Heal the land";
    public static final String DESCRIPTION = "Everything ki fights broke in the world you're in comes back, all at once.";
    static final String COMMAND = "execute as %player% at @s run dmzzero heal wish";

    private HealWish() {
    }

    public static ZeroWishes.Offer offer() {
        if (!ZeroConfig.SERVER.healing.get() || !ZeroConfig.SERVER.healWish.get()) return null;
        return new ZeroWishes.Offer(wish(), ZeroConfig.SERVER.healWishDragons.get());
    }

    public static void addTo() {
        ZeroWishes.refresh();
    }

    static Wish wish() {
        CommandWish w = new CommandWish(NAME, DESCRIPTION, COMMAND);
        w.setRepeatable(true);
        return w;
    }

    public static Component refusal(ServerPlayer player, Component dragon) {
        return refusal(player.serverLevel(), dragon);
    }

    public static Component refusal(ServerLevel level, Component dragon) {
        if (WorldHealing.waiting(level)) return null;
        return Component.translatableWithFallback("message.dmzzero.heal.wish.refused",
                "The land here has nothing left to heal. %s waits: right-click it to choose another wish.", dragon).withStyle(ChatFormatting.RED);
    }

    public static Wish find(String dragon) {
        return ZeroWishes.find(dragon, NAME);
    }
}

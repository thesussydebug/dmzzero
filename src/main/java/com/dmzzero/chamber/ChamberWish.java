package com.dmzzero.chamber;

import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroWishes;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.wishes.CommandWish;

public final class ChamberWish {
    public static final String NAME = "More time in the Time Chamber";
    static final String COMMAND = "execute as %player% at @s run dmzzero chamber wish";

    private ChamberWish() {
    }

    public static ZeroWishes.Offer offer() {
        if (!ZeroConfig.SERVER.chamberWish.get() || ZeroConfig.SERVER.chamberLimitDays.get() <= 0) return null;
        return new ZeroWishes.Offer(wish(), ZeroConfig.SERVER.chamberWishDragons.get());
    }

    public static void addTo() {
        ZeroWishes.refresh();
    }

    static Wish wish() {
        int days = ZeroConfig.SERVER.chamberWishDays.get();
        CommandWish w = new CommandWish(NAME, "The Time Chamber's door opens for you for " + days + " more in-game days.", COMMAND);
        w.setRepeatable(true);
        return w;
    }

    public static Wish find(String dragon) {
        return ZeroWishes.find(dragon, NAME);
    }
}

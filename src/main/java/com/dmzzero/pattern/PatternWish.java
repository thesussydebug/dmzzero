package com.dmzzero.pattern;

import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroWishes;
import com.dragonminez.common.wish.Wish;
import com.dragonminez.common.wish.wishes.CommandWish;

public final class PatternWish {
    public static final String NAME = "Clothing patterns of your choice";
    static final String COMMAND = "execute as %player% at @s run dmzzero pattern wish";

    private PatternWish() {
    }

    public static ZeroWishes.Offer offer() {
        if (!ZeroConfig.SERVER.patternWish.get()) return null;
        return new ZeroWishes.Offer(wish(), ZeroConfig.SERVER.patternWishDragons.get());
    }

    public static void addTo() {
        ZeroWishes.refresh();
    }

    static Wish wish() {
        int picks = ZeroConfig.SERVER.patternPicks.get();
        CommandWish w = new CommandWish(NAME, "Pick " + picks + " gi, armor or outfit patterns from every one there is.", COMMAND);
        w.setRepeatable(true);
        return w;
    }

    public static Wish find(String dragon) {
        return ZeroWishes.find(dragon, NAME);
    }
}

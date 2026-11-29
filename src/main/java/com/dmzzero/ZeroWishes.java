package com.dmzzero;

import com.dmzzero.chamber.ChamberWish;
import com.dmzzero.heal.HealWish;
import com.dmzzero.pattern.PatternWish;

/** Every wish DMZ Zero adds to a dragon. */
public final class ZeroWishes {
    private ZeroWishes() {
    }

    /** Called each time DragonMineZ has read its wish lists again, which drops wishes that aren't in its files. */
    public static void addAll() {
        HealWish.addTo();
        ChamberWish.addTo();
        PatternWish.addTo();
    }
}

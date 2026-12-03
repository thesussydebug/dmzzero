package com.dmzzero;

import com.dmzzero.chamber.ChamberWish;
import com.dmzzero.heal.HealWish;
import com.dmzzero.moon.MoonWish;
import com.dmzzero.pattern.PatternWish;
import com.dragonminez.common.wish.DragonWishRegistry;
import com.dragonminez.common.wish.Wish;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Every wish DMZ Zero adds to a dragon. */
public final class ZeroWishes {
    private ZeroWishes() {
    }

    /** Called each time DragonMineZ has read its wish lists again, which drops wishes that aren't in its files. */
    public static void addAll() {
        HealWish.addTo();
        ChamberWish.addTo();
        PatternWish.addTo();
        MoonWish.update();
    }

    public static int add(Wish wish, String... dragons) {
        Map<String, List<Wish>> now = DragonWishRegistry.getServerWishes();
        if (now == null) return 0;
        Map<String, List<Wish>> next = new HashMap<>(now);
        int added = 0;
        for (String dragon : dragons) {
            List<Wish> list = next.get(dragon);
            if (list == null || has(list, wish.getName())) continue;
            List<Wish> more = new ArrayList<>(list);
            more.add(wish);
            next.put(dragon, List.copyOf(more));
            added++;
        }
        if (added > 0) DragonWishRegistry.setServerWishes(Map.copyOf(next));
        return added;
    }

    public static int remove(String name) {
        Map<String, List<Wish>> now = DragonWishRegistry.getServerWishes();
        if (now == null) return 0;
        Map<String, List<Wish>> next = new HashMap<>(now);
        int removed = 0;
        for (Map.Entry<String, List<Wish>> e : now.entrySet()) {
            if (!has(e.getValue(), name)) continue;
            next.put(e.getKey(), e.getValue().stream().filter(w -> !name.equals(w.getName())).toList());
            removed++;
        }
        if (removed > 0) DragonWishRegistry.setServerWishes(Map.copyOf(next));
        return removed;
    }

    public static boolean has(List<Wish> list, String name) {
        for (Wish w : list) if (name.equals(w.getName())) return true;
        return false;
    }

    public static Wish find(String dragon, String name) {
        Map<String, List<Wish>> now = DragonWishRegistry.getServerWishes();
        List<Wish> list = now == null ? null : now.get(dragon);
        if (list == null) return null;
        for (Wish w : list) if (name.equals(w.getName())) return w;
        return null;
    }
}

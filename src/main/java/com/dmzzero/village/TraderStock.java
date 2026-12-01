package com.dmzzero.village;

import java.util.List;

public final class TraderStock {
    public static final List<Good> GOODS = List.of(
            new Good("namek_moss", 2, 2, 8),
            new Good("oozaru_root", 1, 6, 4),
            new Good("katchin_sprout", 1, 8, 3),
            new Good("meteor_flower", 1, 6, 4),
            new Good("aura_lily", 1, 6, 4),
            new Good("hermit_fern", 1, 10, 2),
            new Good("zenkai_lotus", 1, 7, 3),
            new Good("kaioshin_fruit", 1, 24, 1),
            new Good("empty_capsule", 2, 3, 8),
            new Good("turtle_scale", 1, 4, 4),
            new Good("cooked_dino_meat", 4, 3, 8),
            new Good("dino_tail_cooked", 2, 4, 6),
            new Good("frog_legs_cooked", 4, 2, 8),
            new Good("giant_fish_cooked", 2, 3, 8),
            new Good("namek_ajissa_sapling", 1, 5, 8),
            new Good("namek_sacred_sapling", 1, 5, 8),
            new Good("trillium_flower", 1, 1, 12),
            new Good("amaryllis_flower", 1, 1, 12));
    private static final int STACK = 64;

    private TraderStock() {
    }

    public record Good(String item, int count, int emeralds, int uses) {
    }

    public static int price(int emeralds, double factor) {
        return (int) Math.max(1, Math.min(STACK, Math.round(emeralds * factor)));
    }
}

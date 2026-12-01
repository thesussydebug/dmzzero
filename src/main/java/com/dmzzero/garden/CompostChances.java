package com.dmzzero.garden;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class CompostChances {
    private static final float LEAVES = 0.3f;
    private static final float SAPLING = 0.3f;
    private static final float GRASS = 0.3f;
    private static final float SEEDS = 0.3f;
    private static final float FERN = 0.65f;
    private static final float FLOWER = 0.65f;
    private static final float LILY_PAD = 0.65f;
    private static final float CROP = 0.65f;

    public static final Map<String, Float> BY_PATH = byPath();

    private CompostChances() {
    }

    private static Map<String, Float> byPath() {
        Map<String, Float> chances = new LinkedHashMap<>();
        put(chances, LEAVES, "namek_ajissa_leaves", "namek_sacred_leaves", "might_tree_leaves", "makai_bush");
        put(chances, SAPLING, "namek_ajissa_sapling", "namek_sacred_sapling");
        put(chances, GRASS, "namek_grass", "namek_sacred_grass");
        put(chances, FERN, "namek_fern", "sacred_fern", "makai_shrub");
        put(chances, FLOWER, "chrysanthemum_flower", "amaryllis_flower", "marigold_flower", "catharanthus_roseus_flower", "trillium_flower",
                "sacred_chrysanthemum_flower", "sacred_amaryllis_flower", "sacred_marigold_flower", "sacred_catharanthus_roseus_flower",
                "sacred_trillium_flower");
        put(chances, LILY_PAD, "lotus_flower");
        put(chances, CROP, "oozaru_root", "meteor_flower", "aura_lily", "hermit_fern", "kaioshin_fruit", "zenkai_lotus", "namek_moss");
        put(chances, SEEDS, "senzu_bean_seeds_red", "senzu_bean_seeds_blue", "senzu_bean_seeds_yellow");
        return Collections.unmodifiableMap(chances);
    }

    private static void put(Map<String, Float> chances, float chance, String... paths) {
        for (String path : paths) chances.put(path, chance);
    }
}

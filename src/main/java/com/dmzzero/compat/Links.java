package com.dmzzero.compat;

import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroRegistry;
import com.dmzzero.diet.Diets;
import com.dmzzero.garden.Plowing;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Links {
    private static final String CREATE = "create";
    private static final String DELIGHT = "farmersdelight";
    private static final String JOURNEYMAP = "journeymap";
    private static final TagKey<Block> HARVESTERS_SKIP = TagKey.create(Registries.BLOCK, new ResourceLocation(CREATE, "non_harvestable"));
    private static final ResourceLocation RICH_SOIL = new ResourceLocation(DELIGHT, "rich_soil_farmland");
    private static volatile boolean mapPlugin;

    private Links() {
    }

    public static void mapPluginStarted() {
        mapPlugin = true;
    }

    public static Map<String, String> states() {
        Map<String, String> out = new LinkedHashMap<>();
        out.put(DmzPlus.MOD_ID, DmzPlus.state());
        out.put(JOURNEYMAP, journeyMap());
        out.put(FtbChunks.MOD_ID, FtbChunks.state());
        out.put(CREATE, create());
        out.put(DELIGHT, farmersDelight());
        out.put(Waystones.MOD_ID, Waystones.state());
        out.put(UltimineReach.MOD_ID, UltimineReach.state());
        return out;
    }

    private static String journeyMap() {
        if (!ModList.get().isLoaded(JOURNEYMAP)) return "absent";
        if (!ZeroConfig.SERVER.cloakMaps.get()) return "off";
        return mapPlugin ? "on" : "notStarted";
    }

    private static String create() {
        if (!ModList.get().isLoaded(CREATE)) return "absent";
        return ZeroRegistry.SENZU_BUSH.get().defaultBlockState().is(HARVESTERS_SKIP) ? "on" : "tagMissing";
    }

    private static String farmersDelight() {
        if (!ModList.get().isLoaded(DELIGHT)) return "absent";
        List<String> missing = new ArrayList<>();
        Block soil = ForgeRegistries.BLOCKS.getValue(RICH_SOIL);
        if (soil == null || !Plowing.farmland(soil.defaultBlockState())) missing.add("richSoilMissing");
        if (ForgeRegistries.ITEMS.tags().getTag(Diets.SWEETS).stream().noneMatch(Links::fromDelight)) missing.add("sweetsMissing");
        return missing.isEmpty() ? "on" : String.join(" ", missing);
    }

    private static boolean fromDelight(Item item) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        return id != null && DELIGHT.equals(id.getNamespace());
    }
}

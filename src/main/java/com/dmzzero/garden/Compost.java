package com.dmzzero.garden;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Compost {
    private static final Set<Item> ADDED = new HashSet<>();

    private Compost() {
    }

    public static void register() {
        if (!ZeroConfig.SERVER.compost.get()) return;
        List<ResourceLocation> missing = new ArrayList<>();
        CompostChances.BY_PATH.forEach((path, chance) -> {
            ResourceLocation id = new ResourceLocation("dragonminez", path);
            Item item = ForgeRegistries.ITEMS.getValue(id);
            if (!ForgeRegistries.ITEMS.containsKey(id)) missing.add(id);
            else if (!ComposterBlock.COMPOSTABLES.containsKey(item)) add(item, chance);
        });
        if (!missing.isEmpty()) DMZZero.LOG.warn("DragonMineZ doesn't have these plants for the composter: {}", missing);
    }

    private static void add(Item item, float chance) {
        ComposterBlock.COMPOSTABLES.put(item, chance);
        ADDED.add(item);
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        if (!level.isClientSide() || !ADDED.contains(event.getItemStack().getItem())) return;
        if (!(level.getBlockState(event.getPos()).getBlock() instanceof ComposterBlock)) return;
        if (!ZeroConfig.read(ZeroConfig.SERVER.compost, false)) event.setUseBlock(Event.Result.DENY);
    }
}

package com.dmzzero.loot;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class NamekOres {
    private static final String DMZ = "dragonminez";
    private static final String NAMEK = "namek_";

    private NamekOres() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent event) {
        BlockState ore = event.getState();
        if (event.getExpToDrop() > 0 || !(ore.getBlock() instanceof DropExperienceBlock) || !(event.getPlayer() instanceof ServerPlayer player)) return;
        Block earth = earthOre(ore.getBlock());
        if (earth == null || !ZeroConfig.SERVER.namekOreXp.get() || !ForgeHooks.isCorrectToolForDrops(ore, player)) return;
        ItemStack tool = player.getMainHandItem();
        event.setExpToDrop(earth.defaultBlockState().getExpDrop(event.getLevel(), event.getLevel().getRandom(), event.getPos(),
                tool.getEnchantmentLevel(Enchantments.BLOCK_FORTUNE), tool.getEnchantmentLevel(Enchantments.SILK_TOUCH)));
    }

    public static Block earthOre(Block ore) {
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(ore);
        if (id == null || !id.getNamespace().equals(DMZ) || !id.getPath().startsWith(NAMEK)) return null;
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id.getPath().substring(NAMEK.length())));
    }
}

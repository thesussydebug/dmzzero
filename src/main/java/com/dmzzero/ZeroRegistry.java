package com.dmzzero;

import com.dmzzero.capsule.CapsuleCaseItem;
import com.dmzzero.capsule.CapsuleCaseMenu;
import com.dmzzero.garden.SenzuBushBlock;
import com.dmzzero.garden.SenzuBushItem;
import com.dmzzero.loot.FindModifier;
import com.dmzzero.senzu.BottomlessBagItem;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

// dmz zero's blocks, items and creative tab. forge turns away a client that lacks a registered block or item, so every
// player needs dmz zero to join a server that runs it
public final class ZeroRegistry {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, DMZZero.MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, DMZZero.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DMZZero.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, DMZZero.MOD_ID);
    private static final DeferredRegister<Codec<? extends IGlobalLootModifier>> LOOT_MODIFIERS =
            DeferredRegister.create(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, DMZZero.MOD_ID);

    // no loot table: SenzuGarden gives the bean back, and only to a player who dug the bush up
    public static final RegistryObject<Block> SENZU_BUSH = BLOCKS.register("senzu_bush",
            () -> new SenzuBushBlock(BlockBehaviour.Properties.of().mapColor(MapColor.PLANT).noCollission().noLootTable()
                    .sound(SoundType.SWEET_BERRY_BUSH).pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Item> SENZU_BUSH_ITEM = ITEMS.register("senzu_bush",
            () -> new SenzuBushItem(SENZU_BUSH.get(), new Item.Properties()));
    public static final RegistryObject<Item> BOTTOMLESS_SENZU_BAG = ITEMS.register("bottomless_senzu_bag",
            () -> new BottomlessBagItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> CAPSULE_CASE = ITEMS.register("capsule_case",
            () -> new CapsuleCaseItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<MenuType<CapsuleCaseMenu>> CAPSULE_CASE_MENU = MENUS.register("capsule_case",
            () -> IForgeMenuType.create(CapsuleCaseMenu::onClient));
    // only there to be drawn as the tab's icon; no tab lists it
    private static final RegistryObject<Item> TAB_ICON = ITEMS.register("tab_icon", () -> new Item(new Item.Properties()));

    static {
        LOOT_MODIFIERS.register("find", () -> FindModifier.CODEC);
        TABS.register("main", ZeroRegistry::mainTab);
    }

    private ZeroRegistry() {
    }

    private static CreativeModeTab mainTab() {
        Item icon = TAB_ICON.get();
        return CreativeModeTab.builder()
                .title(Component.translatableWithFallback("itemGroup.dmzzero", "DMZ Zero"))
                .icon(() -> new ItemStack(icon))
                .displayItems((parameters, output) -> {
                    if (!registeredHere()) return;
                    output.accept(BOTTOMLESS_SENZU_BAG.get());
                    output.accept(CAPSULE_CASE.get());
                    output.accept(SENZU_BUSH_ITEM.get());
                })
                .build();
    }

    public static boolean registeredHere() {
        return SENZU_BUSH_ITEM.isPresent();
    }

    static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        TABS.register(modBus);
        MENUS.register(modBus);
        LOOT_MODIFIERS.register(modBus);
    }
}

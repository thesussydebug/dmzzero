package com.dmzzero.compat.jei;

import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroRegistry;
import com.dmzzero.bottle.HealingBottle;
import com.dmzzero.garden.SenzuMath;
import com.dmzzero.saibamen.SaibamanSeeds;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

final class InfoPages {
    private static final ResourceLocation SENZU_BEAN = new ResourceLocation("dragonminez", "senzu_bean");
    private static final ResourceLocation MIGHT_FRUIT = new ResourceLocation("dragonminez", "might_tree_fruit");
    private static final ResourceLocation AJISSA_SAPLING = new ResourceLocation("dragonminez", "namek_ajissa_sapling");
    private static final List<Supplier<Page>> PAGES = List.of(
            InfoPages::senzuBean, InfoPages::senzuBush, InfoPages::saibamanSeed, InfoPages::bottomlessBag,
            InfoPages::capsuleCase, InfoPages::healingBottle, InfoPages::mightTreeFruit, InfoPages::ajissaSapling);

    record Page(ItemStack stack, List<Component> lines) {
    }

    private InfoPages() {
    }

    static Object source() {
        return all().stream().map(Page::lines).toList();
    }

    static List<Page> all() {
        List<Page> pages = new ArrayList<>(BlockPages.all());
        if (!ZeroRegistry.registeredHere()) return pages;
        for (Supplier<Page> page : PAGES) {
            Page p = page.get();
            if (p != null) pages.add(p);
        }
        return pages;
    }

    static ItemStack saibamanSeedStack() {
        return SaibamanSeeds.seed(1);
    }

    private static Page senzuBean() {
        ItemStack stack = dmzItem(SENZU_BEAN);
        if (stack.isEmpty() || !on(ZeroConfig.SERVER.senzuGarden)) return null;
        List<Component> lines = new ArrayList<>();
        lines.add(text("senzu_bean", "Right-click the top of farmland with a senzu bean and it takes root as a Senzu Bush. The bush gives beans every %s in-game days.",
                SenzuMath.plain(ZeroConfig.read(ZeroConfig.SERVER.senzuRipenDays, 3.0))));
        double speed = ZeroConfig.read(ZeroConfig.SERVER.korinSpeed, 2.0);
        if (ZeroConfig.read(ZeroConfig.SERVER.korinRange, 32) > 0 && speed > 1) {
            lines.add(text("senzu_bean_korin", "A bush planted near Korin ripens %s times as fast.", SenzuMath.plain(speed)));
        }
        return new Page(stack, lines);
    }

    private static Page senzuBush() {
        if (!on(ZeroConfig.SERVER.senzuGarden)) return null;
        return new Page(new ItemStack(ZeroRegistry.SENZU_BUSH_ITEM.get()), List.of(
                text("senzu_bush", "Found in the DMZ Zero creative tab. Right-click the top of farmland to plant a Senzu Bush, the way you would with a senzu bean."),
                text("senzu_bush_limit", "You can have %s bushes growing at once.", ZeroConfig.read(ZeroConfig.SERVER.senzuBushes, 3))));
    }

    private static Page saibamanSeed() {
        if (!on(ZeroConfig.SERVER.saibamanSeeds)) return null;
        double chance = ZeroConfig.read(ZeroConfig.SERVER.seedChance, 0.35) * 100;
        return new Page(saibamanSeedStack(), List.of(
                text("saibaman_seed", "A wild Saibaman that a player kills drops one about %s%% of the time.", SenzuMath.plain(chance)),
                text("saibaman_seed_plant", "Plant it in farmland or dirt, and %s seconds later one of DMZ's Saibamen climbs out. It waits while nobody is near, and on Peaceful.",
                        ZeroConfig.read(ZeroConfig.SERVER.sproutSeconds, 60))));
    }

    private static Page bottomlessBag() {
        if (!on(ZeroConfig.SERVER.senzuBottomlessBag)) return null;
        return new Page(new ItemStack(ZeroRegistry.BOTTOMLESS_SENZU_BAG.get()), List.of(
                text("bottomless_bag", "Only in the DMZ Zero creative tab."),
                text("bottomless_bag_use", "It holds up to 2,147,483,647 senzu beans of any kind, and otherwise works like DMZ's Senzu Bag.")));
    }

    private static Page capsuleCase() {
        if (!on(ZeroConfig.SERVER.capsuleCase)) return null;
        return new Page(new ItemStack(ZeroRegistry.CAPSULE_CASE.get()), List.of(
                text("capsule_case", "Holds DMZ's stat, mastery and empty capsules, a stack in each of its 12 compartments. With DMZ Ultra or the Capsule mod installed, it holds their capsules too. Use it to open it, or right-click capsules onto it.")));
    }

    private static Page healingBottle() {
        if (!ZeroRegistry.HEALING_BOTTLE.isPresent() || !on(ZeroConfig.SERVER.healingBottles)) return null;
        return new Page(new ItemStack(ZeroRegistry.HEALING_BOTTLE.get()), List.of(
                text("healing_bottle", "Right-click Healing Liquid with a glass bottle to fill it. The liquid stays where it is."),
                text("healing_bottle_drink", "Drinking it restores %s%% of your health, ki and stamina. You can drink one every %s seconds.",
                        HealingBottle.percent(), ZeroConfig.read(ZeroConfig.SERVER.healingBottleCooldown, 15))));
    }

    private static Page mightTreeFruit() {
        ItemStack stack = dmzItem(MIGHT_FRUIT);
        if (stack.isEmpty() || !on(ZeroConfig.SERVER.mightTree)) return null;
        return new Page(stack, List.of(
                text("might_fruit", "Crouch and right-click the top of grass or dirt with it to plant a Tree of Might."),
                text("might_fruit_tree", "The tree finishes growing in %s in-game days, turns the grass around it into coarse dirt, and bears a new fruit every %s in-game days.",
                        SenzuMath.plain(ZeroConfig.read(ZeroConfig.SERVER.mightGrowDays, 3.0)),
                        SenzuMath.plain(ZeroConfig.read(ZeroConfig.SERVER.mightFruitDays, 2.0)))));
    }

    private static Page ajissaSapling() {
        ItemStack stack = dmzItem(AJISSA_SAPLING);
        if (stack.isEmpty() || !on(ZeroConfig.SERVER.ajissaGrowth)) return null;
        return new Page(stack, List.of(
                text("ajissa_sapling", "A Namekian who plants it gets a full Ajissa tree within %s in-game hours. Saplings anyone else plants grow at the normal pace.",
                        SenzuMath.plain(ZeroConfig.read(ZeroConfig.SERVER.ajissaHours, 24.0)))));
    }

    private static boolean on(ForgeConfigSpec.BooleanValue setting) {
        return ZeroConfig.read(setting, true);
    }

    private static ItemStack dmzItem(ResourceLocation id) {
        Item item = ForgeRegistries.ITEMS.getValue(id);
        return item == null || item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }

    static Component text(String page, String english, Object... args) {
        return Component.translatableWithFallback("jei.dmzzero.info." + page, english, args);
    }
}

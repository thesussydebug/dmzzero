package com.dmzzero.village;

import com.dmzzero.ZeroConfig;
import net.minecraft.Util;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraftforge.registries.ForgeRegistries;

public final class TraderGoods {
    private static final int XP = 1;
    private static final float PRICE_MULTIPLIER = 0.05f;

    private TraderGoods() {
    }

    public static void stock(WanderingTrader trader) {
        if (trader.level().isClientSide() || !ZeroConfig.SERVER.traderGoods.get()) return;
        MerchantOffers offers = trader.getOffers();
        int left = ZeroConfig.SERVER.traderGoodsCount.get();
        for (TraderStock.Good good : Util.shuffledCopy(TraderStock.GOODS.toArray(TraderStock.Good[]::new), trader.getRandom())) {
            if (left == 0) return;
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("dragonminez", good.item()));
            if (item == null || item == Items.AIR) continue;
            offers.add(offer(good, item));
            left--;
        }
    }

    private static MerchantOffer offer(TraderStock.Good good, Item item) {
        int emeralds = TraderStock.price(good.emeralds(), ZeroConfig.SERVER.traderPrices.get());
        return new MerchantOffer(new ItemStack(Items.EMERALD, emeralds), new ItemStack(item, good.count()), good.uses(), XP, PRICE_MULTIPLIER);
    }
}

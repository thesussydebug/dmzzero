package com.dmzzero.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

public final class FindModifier extends LootModifier {
    public static final Codec<FindModifier> CODEC = RecordCodecBuilder.create(instance -> codecStart(instance)
            .and(StringRepresentable.fromEnum(Find::values).fieldOf("find").forGetter(m -> m.find))
            .apply(instance, FindModifier::new));

    private final Find find;

    private FindModifier(LootItemCondition[] conditions, Find find) {
        super(conditions);
        this.find = find;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context) {
        if (!find.happens(context.getRandom().nextDouble())) return loot;
        ObjectArrayList<ItemStack> goods = roll(context);
        if (goods.isEmpty()) return loot;
        if (!find.adds()) return goods;
        loot.addAll(goods);
        return loot;
    }

    @SuppressWarnings("deprecation")
    private ObjectArrayList<ItemStack> roll(LootContext context) {
        ObjectArrayList<ItemStack> goods = new ObjectArrayList<>();
        LootTable table = context.getResolver().getLootTable(find.table());
        table.getRandomItemsRaw(context, LootTable.createStackSplitter(context.getLevel(), goods::add));
        return goods;
    }

    @Override
    public Codec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}

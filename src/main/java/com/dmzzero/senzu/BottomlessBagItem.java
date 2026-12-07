package com.dmzzero.senzu;

import com.dmzzero.ZeroConfig;
import com.dragonminez.common.init.item.consumables.SenzuBagItem;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.wrapper.PlayerMainInvWrapper;

import javax.annotation.Nullable;
import java.util.List;

public final class BottomlessBagItem extends Item {
    public BottomlessBagItem(Properties properties) {
        super(properties);
    }

    public static boolean on() {
        return ZeroConfig.read(ZeroConfig.SERVER.senzuBottomlessBag, false);
    }

    public static int count(ItemStack bag) {
        return BeanStore.total(contents(bag));
    }

    public static int insert(ItemStack bag, ItemStack beans) {
        if (!SenzuBagItem.isAllowed(beans)) return 0;
        int moved = BeanStore.add(bag.getOrCreateTag(), beans.copyWithCount(1).save(new CompoundTag()), beans.getCount());
        beans.shrink(moved);
        return moved;
    }

    @Override
    public boolean overrideStackedOnOther(ItemStack bag, Slot slot, ClickAction action, Player player) {
        if (action != ClickAction.SECONDARY) return false;
        ItemStack there = slot.getItem();
        if (!there.isEmpty() && !SenzuBagItem.isAllowed(there)) return false;
        if (!on()) return true;
        if (there.isEmpty()) {
            ItemStack out = takeStack(bag);
            if (!out.isEmpty()) {
                insert(bag, slot.safeInsert(out));
                clickSound(player, SoundEvents.BUNDLE_REMOVE_ONE);
            }
        } else if (insert(bag, slot.safeTake(there.getCount(), BeanStore.MAX - count(bag), player)) > 0) {
            clickSound(player, SoundEvents.BUNDLE_INSERT);
        }
        return true;
    }

    @Override
    public boolean overrideOtherStackedOnMe(ItemStack bag, ItemStack cursor, Slot slot, ClickAction action, Player player,
                                            SlotAccess access) {
        if (action != ClickAction.SECONDARY || !slot.allowModification(player)) return false;
        if (!cursor.isEmpty() && !SenzuBagItem.isAllowed(cursor)) return false;
        if (!on()) return true;
        if (cursor.isEmpty()) {
            ItemStack out = takeStack(bag);
            if (!out.isEmpty()) {
                access.set(out);
                clickSound(player, SoundEvents.BUNDLE_REMOVE_ONE);
            }
        } else if (insert(bag, cursor) > 0) {
            clickSound(player, SoundEvents.BUNDLE_INSERT);
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack bag = player.getItemInHand(hand);
        if (!on()) {
            if (!level.isClientSide()) player.displayClientMessage(offLine(), true);
            return InteractionResultHolder.fail(bag);
        }
        if (level.isClientSide()) {
            return count(bag) > 0 ? InteractionResultHolder.success(bag) : InteractionResultHolder.fail(bag);
        }
        boolean done = player.isShiftKeyDown() ? eat(bag, level, player) : unload(bag, level, player);
        if (!done) return InteractionResultHolder.fail(bag);
        player.awardStat(Stats.ITEM_USED.get(this));
        return InteractionResultHolder.consume(bag);
    }

    @Override
    public void appendHoverText(ItemStack bag, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        if (!on()) lines.add(offLine().withStyle(ChatFormatting.GRAY));
        CompoundTag contents = contents(bag);
        for (int i = 0; i < BeanStore.size(contents); i++) {
            lines.add(Component.translatable("item.dragonminez.senzu_bean_bag.entry",
                            ItemStack.of(BeanStore.bean(contents, i)).getHoverName(), BeanStore.amount(contents, i))
                    .withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("item.dragonminez.senzu_bean_bag.fullness", count(bag), BeanStore.MAX)
                .withStyle(ChatFormatting.GRAY));
    }

    private static ItemStack takeStack(ItemStack bag) {
        CompoundTag contents = contents(bag);
        if (BeanStore.size(contents) == 0) return ItemStack.EMPTY;
        ItemStack kind = ItemStack.of(BeanStore.bean(contents, 0));
        if (kind.isEmpty()) return ItemStack.EMPTY;
        return kind.copyWithCount(BeanStore.remove(contents, 0, kind.getMaxStackSize()));
    }

    private static boolean eat(ItemStack bag, Level level, Player player) {
        CompoundTag contents = contents(bag);
        for (int i = 0; i < BeanStore.size(contents); i++) {
            ItemStack bean = ItemStack.of(BeanStore.bean(contents, i));
            FoodProperties food = bean.getFoodProperties(player);
            if (food == null || !player.canEat(food.canAlwaysEat()) || player.getCooldowns().isOnCooldown(bean.getItem())
                    || ForgeEventFactory.onItemUseStart(player, bean, bean.getUseDuration()) < 0) {
                continue;
            }
            BeanStore.remove(contents, i, 1);
            ForgeEventFactory.onItemUseFinish(player, bean.copy(), 0, bean.finishUsingItem(level, player));
            return true;
        }
        return false;
    }

    private static boolean unload(ItemStack bag, Level level, Player player) {
        ItemStack out = takeStack(bag);
        if (out.isEmpty()) return false;
        int taken = out.getCount();
        ItemStack left = ItemHandlerHelper.insertItemStacked(new PlayerMainInvWrapper(player.getInventory()), out, false);
        int moved = taken - left.getCount();
        insert(bag, left);
        if (moved > 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 0.8F, pitch(player));
        }
        return moved > 0;
    }

    private static CompoundTag contents(ItemStack bag) {
        CompoundTag tag = bag.getTag();
        return tag == null ? new CompoundTag() : tag;
    }

    private static MutableComponent offLine() {
        return Component.translatableWithFallback("item.dmzzero.bottomless_senzu_bag.off",
                "This server has the Bottomless Senzu Bag turned off.");
    }

    private static void clickSound(Player player, SoundEvent sound) {
        player.playSound(sound, 0.8F, pitch(player));
    }

    private static float pitch(Player player) {
        return 0.8F + player.level().getRandom().nextFloat() * 0.4F;
    }
}

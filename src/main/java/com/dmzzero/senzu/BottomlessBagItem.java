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

// a senzu bag that holds up to the integer limit, kept as counts by BeanStore. it takes what dmz's bag takes, and
// clicks, eats and unloads the way dmz's bag does
public final class BottomlessBagItem extends Item {
    public BottomlessBagItem(Properties properties) {
        super(properties);
    }

    /** The server's setting. Off, the bag does nothing and keeps its beans. */
    public static boolean on() {
        return ZeroConfig.read(ZeroConfig.SERVER.senzuBottomlessBag, false);
    }

    public static int count(ItemStack bag) {
        return BeanStore.total(contents(bag));
    }

    /** Moves as many of the beans as fit into the bag, shrinking the stack. Returns how many moved. */
    public static int insert(ItemStack bag, ItemStack beans) {
        if (!SenzuBagItem.isAllowed(beans)) return 0;
        int moved = BeanStore.add(bag.getOrCreateTag(), beans.copyWithCount(1).save(new CompoundTag()), beans.getCount());
        beans.shrink(moved);
        return moved;
    }

    // the bag on the cursor, clicked onto a slot. false leaves the click to vanilla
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

    // the cursor clicked onto the bag in its slot. false leaves the click to vanilla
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

    // as dmz's bag: sneak to eat one, otherwise unload a stack. the client only swings; the server does it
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

    // dmz's own tooltip lines, with this bag's amounts and limit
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

    // up to one stack of the newest kind; empty when there is none
    private static ItemStack takeStack(ItemStack bag) {
        CompoundTag contents = contents(bag);
        if (BeanStore.size(contents) == 0) return ItemStack.EMPTY;
        ItemStack kind = ItemStack.of(BeanStore.bean(contents, 0));
        if (kind.isEmpty()) return ItemStack.EMPTY;
        return kind.copyWithCount(BeanStore.remove(contents, 0, kind.getMaxStackSize()));
    }

    // the same checks and events dmz's bag eats with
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
        // not Inventory.add: in creative that throws away whatever doesn't fit
        ItemStack left = ItemHandlerHelper.insertItemStacked(new PlayerMainInvWrapper(player.getInventory()), out, false);
        int moved = taken - left.getCount();
        insert(bag, left);
        if (moved > 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.BUNDLE_REMOVE_ONE, SoundSource.PLAYERS, 0.8F, pitch(player));
        }
        return moved > 0;
    }

    // for reading and taking out; a bag with no tag keeps none, or looking at it on the client would make it differ from the server's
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

package com.dmzzero.capsule;

import com.dmzzero.DMZZero;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// what's in a capsule case. everything that reads or changes a case's capsules goes through here, by CaseStore's rules
public final class CaseContents {
    public static final TagKey<Item> CAPSULES = ItemTags.create(new ResourceLocation(DMZZero.MOD_ID, "capsules"));

    private CaseContents() {
    }

    /** Whether a case takes this. A datapack can't tag in a case or a shulker box, which would nest without end. */
    public static boolean accepts(ItemStack stack) {
        return stack.is(CAPSULES) && !(stack.getItem() instanceof CapsuleCaseItem)
                && stack.getItem().canFitInsideContainerItems();
    }

    /** One case, and not a stack of them. Commands can stack cases, and splitting that stack would copy the capsules. */
    public static boolean usable(ItemStack stack) {
        return stack.getItem() instanceof CapsuleCaseItem && stack.getCount() == 1;
    }

    /** The entries exactly as the case has them saved. */
    public static ListTag saved(ItemStack capsuleCase) {
        return CaseStore.list(capsuleCase.getTag());
    }

    /** The stack in each compartment. What was saved stays in even if the tag no longer lists it. */
    public static ItemStack[] load(ItemStack capsuleCase) {
        CompoundTag[] entries = CaseStore.byCompartment(saved(capsuleCase));
        ItemStack[] held = new ItemStack[CaseStore.COMPARTMENTS];
        for (int i = 0; i < held.length; i++) held[i] = entries[i] == null ? ItemStack.EMPTY : stack(entries[i]);
        return held;
    }

    public static void save(ItemStack capsuleCase, ItemStack[] held) {
        ListTag list = new ListTag();
        for (int i = 0; i < held.length; i++) {
            if (held[i].isEmpty()) continue;
            list.add(CaseStore.entry(i, held[i].copyWithCount(1).save(new CompoundTag()), held[i].getCount()));
        }
        CompoundTag tag = capsuleCase.getOrCreateTag();
        CaseStore.put(tag, list);
        if (tag.isEmpty()) capsuleCase.setTag(null);
    }

    /** How many more of these the case has room for. */
    public static int room(ItemStack capsuleCase, ItemStack capsules) {
        if (!usable(capsuleCase) || !accepts(capsules)) return 0;
        return Arrays.stream(spread(load(capsuleCase), capsules, Integer.MAX_VALUE)).sum();
    }

    /** Moves as many of the capsules as fit into the case, shrinking the stack. Returns how many moved. */
    public static int insert(ItemStack capsuleCase, ItemStack capsules) {
        if (!usable(capsuleCase) || !accepts(capsules)) return 0;
        ItemStack[] held = load(capsuleCase);
        int[] added = spread(held, capsules, capsules.getCount());
        for (int i = 0; i < held.length; i++) {
            if (added[i] > 0) held[i] = capsules.copyWithCount(held[i].getCount() + added[i]);
        }
        int moved = Arrays.stream(added).sum();
        if (moved > 0) {
            save(capsuleCase, held);
            capsules.shrink(moved);
        }
        return moved;
    }

    /** The case's capsules, one stack per kind with all of that kind in it. */
    public static List<ItemStack> kinds(ItemStack capsuleCase) {
        List<ItemStack> kinds = new ArrayList<>();
        for (ItemStack stack : load(capsuleCase)) {
            if (stack.isEmpty()) continue;
            kinds.stream().filter(k -> ItemStack.isSameItemSameTags(k, stack)).findFirst()
                    .ifPresentOrElse(k -> k.grow(stack.getCount()), () -> kinds.add(stack));
        }
        return kinds;
    }

    private static int[] spread(ItemStack[] held, ItemStack capsules, int offered) {
        int[] same = new int[held.length];
        for (int i = 0; i < held.length; i++) {
            boolean fits = held[i].isEmpty() || ItemStack.isSameItemSameTags(held[i], capsules);
            same[i] = fits ? held[i].getCount() : CaseStore.OTHER;
        }
        return CaseStore.spread(same, CaseStore.limit(capsules.getMaxStackSize()), offered);
    }

    private static ItemStack stack(CompoundTag entry) {
        ItemStack capsule = ItemStack.of(CaseStore.capsule(entry));
        return capsule.isEmpty() ? ItemStack.EMPTY : capsule.copyWithCount(CaseStore.amount(entry, capsule.getMaxStackSize()));
    }
}

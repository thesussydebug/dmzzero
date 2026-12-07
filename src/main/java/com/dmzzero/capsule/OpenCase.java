package com.dmzzero.capsule;

import net.minecraft.nbt.ListTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.stream.IntStream;

final class OpenCase extends SimpleContainer {
    private final Inventory inventory;
    private final int slot;
    private ListTag saved;
    private boolean gone;

    OpenCase(Inventory inventory, int slot) {
        super(CaseContents.load(inventory.getItem(slot)));
        this.inventory = inventory;
        this.slot = slot;
        this.saved = CaseContents.saved(inventory.getItem(slot)).copy();
    }

    boolean there() {
        ItemStack held = inventory.getItem(slot);
        if (!CaseContents.usable(held) || !CaseContents.saved(held).equals(saved)) gone = true;
        return !gone;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (!there()) return;
        ItemStack held = inventory.getItem(slot);
        CaseContents.save(held, IntStream.range(0, getContainerSize()).mapToObj(this::getItem).toArray(ItemStack[]::new));
        saved = CaseContents.saved(held).copy();
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        return there() && CaseContents.accepts(stack);
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        return there() ? super.removeItem(index, count) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        if (!there()) return ItemStack.EMPTY;
        ItemStack removed = super.removeItemNoUpdate(index);
        setChanged();
        return removed;
    }
}

package com.dmzzero.capsule;

import net.minecraft.nbt.ListTag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.stream.IntStream;

// the server's compartments of an open case, saved into the case on every change. the case is known by its slot and by
// holding exactly what was last saved, not by its ItemStack object, which vanilla may replace with an equal copy.
// anything else in that slot shuts this for good, and nothing is written to it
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

    // the rest is for mods that skip the slots: they can't put in what a case doesn't take, or take what left with it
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

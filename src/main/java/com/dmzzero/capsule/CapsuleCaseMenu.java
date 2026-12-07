package com.dmzzero.capsule;

import com.dmzzero.ZeroRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.BooleanSupplier;

public final class CapsuleCaseMenu extends AbstractContainerMenu {
    public static final int COLUMNS = 6;
    public static final int CASE_X = 15;
    public static final int CASE_Y = 77;
    public static final int PITCH = 26;
    public static final int INVENTORY_X = 8;
    public static final int INVENTORY_Y = 150;
    private static final int CELL = 18;
    private static final int HOTBAR_GAP = 4;
    private static final int PLAYER_SLOTS = CaseStore.COMPARTMENTS;
    private static final int ALL_SLOTS = PLAYER_SLOTS + Inventory.INVENTORY_SIZE;

    private final int caseSlot;
    private final BooleanSupplier open;

    public CapsuleCaseMenu(int id, Inventory inventory, int caseSlot) {
        this(id, inventory, caseSlot, new OpenCase(inventory, caseSlot));
    }

    private CapsuleCaseMenu(int id, Inventory inventory, int caseSlot, OpenCase compartments) {
        this(id, inventory, caseSlot, compartments, compartments::there);
    }

    private CapsuleCaseMenu(int id, Inventory inventory, int caseSlot, Container compartments, BooleanSupplier open) {
        super(ZeroRegistry.CAPSULE_CASE_MENU.get(), id);
        this.caseSlot = caseSlot;
        this.open = open;
        for (int i = 0; i < CaseStore.COMPARTMENTS; i++) {
            addSlot(new Compartment(compartments, i, CASE_X + i % COLUMNS * PITCH, CASE_Y + i / COLUMNS * PITCH));
        }
        for (int i = Inventory.getSelectionSize(); i < Inventory.INVENTORY_SIZE; i++) {
            int row = i / Inventory.getSelectionSize() - 1;
            addPlayerSlot(inventory, i, INVENTORY_Y + row * CELL);
        }
        for (int i = 0; i < Inventory.getSelectionSize(); i++) {
            addPlayerSlot(inventory, i, INVENTORY_Y + 3 * CELL + HOTBAR_GAP);
        }
    }

    public static CapsuleCaseMenu onClient(int id, Inventory inventory, FriendlyByteBuf data) {
        return new CapsuleCaseMenu(id, inventory, data.readVarInt(), new SimpleContainer(CaseStore.COMPARTMENTS), () -> true);
    }

    private void addPlayerSlot(Inventory inventory, int index, int y) {
        int x = INVENTORY_X + index % Inventory.getSelectionSize() * CELL;
        addSlot(index == caseSlot ? new Locked(inventory, index, x, y) : new Slot(inventory, index, x, y));
    }

    @Override
    public boolean stillValid(Player player) {
        return player.isAlive() && !player.isSpectator() && CapsuleCaseItem.on() && open.getAsBoolean();
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (type == ClickType.SWAP && button == caseSlot) return;
        super.clicked(slot, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index < CaseStore.COMPARTMENTS) moveItemStackTo(stack, PLAYER_SLOTS, ALL_SLOTS, true);
        else putIn(stack);
        if (stack.getCount() == before.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    private void putIn(ItemStack stack) {
        for (boolean empties : new boolean[]{false, true}) {
            for (Slot slot : slots.subList(0, CaseStore.COMPARTMENTS)) {
                if (slot.hasItem() != empties) slot.safeInsert(stack);
            }
        }
    }

    private final class Compartment extends Slot {
        private Compartment(Container compartments, int index, int x, int y) {
            super(compartments, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return CapsuleCaseItem.on() && CaseContents.accepts(stack) && open.getAsBoolean();
        }

        @Override
        public boolean mayPickup(Player player) {
            return open.getAsBoolean();
        }
    }

    private static final class Locked extends Slot {
        private Locked(Inventory inventory, int index, int x, int y) {
            super(inventory, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }
}

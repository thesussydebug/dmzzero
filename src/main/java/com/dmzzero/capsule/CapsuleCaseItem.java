package com.dmzzero.capsule;

import com.dmzzero.ZeroConfig;
import com.dmzzero.mixin.CapsuleItemAccess;
import com.dragonminez.common.config.ConfigManager;
import com.dragonminez.common.config.GeneralServerConfig;
import com.dragonminez.common.init.item.consumables.CapsuleItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.List;
import java.util.stream.Stream;

// bulma's capsule case: opens on its 12 compartments, and takes capsules right-clicked onto it the way a senzu bag does
public final class CapsuleCaseItem extends Item {
    public CapsuleCaseItem(Properties properties) {
        super(properties);
    }

    /** The server's setting. Off, the case stays shut and keeps its capsules. */
    public static boolean on() {
        return ZeroConfig.read(ZeroConfig.SERVER.capsuleCase, false);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack capsuleCase = player.getItemInHand(hand);
        if (!on()) {
            if (!level.isClientSide()) player.displayClientMessage(offLine(), true);
            return InteractionResultHolder.fail(capsuleCase);
        }
        // a machine's fake player would be left holding an open menu
        if (!CaseContents.usable(capsuleCase) || player instanceof FakePlayer) return InteractionResultHolder.fail(capsuleCase);
        if (player instanceof ServerPlayer opener) {
            int slot = hand == InteractionHand.MAIN_HAND ? opener.getInventory().selected : Inventory.SLOT_OFFHAND;
            NetworkHooks.openScreen(opener, new SimpleMenuProvider((id, inventory, p) -> new CapsuleCaseMenu(id, inventory, slot),
                    capsuleCase.getHoverName()), data -> data.writeVarInt(slot));
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return InteractionResultHolder.sidedSuccess(capsuleCase, level.isClientSide());
    }

    // the case on the cursor, clicked onto capsules in a slot. false leaves the click to vanilla
    @Override
    public boolean overrideStackedOnOther(ItemStack capsuleCase, Slot slot, ClickAction action, Player player) {
        ItemStack there = slot.getItem();
        if (action != ClickAction.SECONDARY || !CaseContents.usable(capsuleCase) || !CaseContents.accepts(there)) return false;
        int room = CaseContents.room(capsuleCase, there);
        if (!on() || room == 0) return true;
        ItemStack taken = slot.safeTake(there.getCount(), room, player);
        if (CaseContents.insert(capsuleCase, taken) > 0) clickSound(player);
        // only if a slot handed out something other than what it showed
        if (!taken.isEmpty()) player.getInventory().placeItemBackInInventory(taken);
        return true;
    }

    // capsules on the cursor, clicked onto the case in its slot. false leaves the click to vanilla
    @Override
    public boolean overrideOtherStackedOnMe(ItemStack capsuleCase, ItemStack cursor, Slot slot, ClickAction action, Player player,
                                            SlotAccess access) {
        if (action != ClickAction.SECONDARY || !CaseContents.usable(capsuleCase) || !CaseContents.accepts(cursor)
                || !slot.allowModification(player)) {
            return false;
        }
        if (on() && CaseContents.insert(capsuleCase, cursor) > 0) clickSound(player);
        return true;
    }

    // burned, blown up or pricked by a cactus, the case spills. emptied too, so being destroyed twice can't spill twice
    @Override
    public void onDestroyed(ItemEntity entity) {
        ItemStack[] held = CaseContents.load(entity.getItem());
        CaseContents.save(entity.getItem(), new ItemStack[0]);
        ItemUtils.onContainerDestroyed(entity, Stream.of(held).filter(stack -> !stack.isEmpty()));
    }

    @Override
    public void appendHoverText(ItemStack capsuleCase, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        if (!on()) lines.add(offLine().withStyle(ChatFormatting.GRAY));
        List<ItemStack> kinds = CaseContents.kinds(capsuleCase);
        for (ItemStack kind : kinds) {
            lines.add(Component.translatableWithFallback("item.dmzzero.capsule_case.entry", "%s x%s", kind.getHoverName(), kind.getCount())
                    .withStyle(ChatFormatting.GRAY));
        }
        if (kinds.isEmpty()) {
            lines.add(Component.translatableWithFallback("item.dmzzero.capsule_case.empty", "Empty").withStyle(ChatFormatting.GRAY));
        }
        CaseTotals totals = totals(kinds);
        if (!totals.isEmpty()) {
            lines.add(Component.translatableWithFallback("item.dmzzero.capsule_case.total", "In all: %s", totals.text()).withStyle(ChatFormatting.GREEN));
        }
    }

    private static CaseTotals totals(List<ItemStack> kinds) {
        CaseTotals totals = new CaseTotals();
        GeneralServerConfig config = ConfigManager.getServerConfig();
        if (config == null || config.getGameplay() == null || config.getGameplay().getCapsules() == null) return totals;
        for (ItemStack kind : kinds) {
            if (!(kind.getItem() instanceof CapsuleItem capsule)) continue;
            CapsuleItemAccess access = (CapsuleItemAccess) capsule;
            GeneralServerConfig.CapsuleValues values = config.getGameplay().getCapsules().getCapsuleValues(access.dmzzero$type());
            if (values == null || values.getPoints() == null) continue;
            Integer tier = access.dmzzero$tierMultiplier();
            totals.add(values.getStats(), values.getPoints() * (tier == null ? 1 : tier), kind.getCount());
        }
        return totals;
    }

    private static MutableComponent offLine() {
        return Component.translatableWithFallback("item.dmzzero.capsule_case.off", "This server has the Capsule Case turned off.");
    }

    private static void clickSound(Player player) {
        player.playSound(SoundEvents.BUNDLE_INSERT, 0.8F, 0.8F + player.level().getRandom().nextFloat() * 0.4F);
    }
}

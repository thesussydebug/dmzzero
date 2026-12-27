package com.dmzzero.bottle;

import com.dmzzero.ZeroConfig;
import com.dmzzero.diet.Diets;
import com.dmzzero.garden.SenzuMath;
import com.dragonminez.common.network.StatsDeltaSync;
import com.dragonminez.common.passives.PassiveEventHandler;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.server.util.BabaReviveService;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class HealingBottle extends Item {
    private static final int DRINK_TICKS = 32;

    public HealingBottle(Properties properties) {
        super(properties);
    }

    static BlockHitResult aim(Player player) {
        return getPlayerPOVHitResult(player.level(), player, ClipContext.Fluid.SOURCE_ONLY);
    }

    public static String percent() {
        return SenzuMath.plain(ZeroConfig.read(ZeroConfig.SERVER.healingBottleRestores, 0.25) * 100);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public int getUseDuration(ItemStack bottle) {
        return DRINK_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack bottle) {
        return UseAnim.DRINK;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack bottle, Level level, LivingEntity drinker) {
        if (!(drinker instanceof Player player)) return bottle;
        if (player instanceof ServerPlayer p) {
            CriteriaTriggers.CONSUME_ITEM.trigger(p, bottle);
            restore(p);
            Diets.drinkWater(p);
            p.getCooldowns().addCooldown(this, ZeroConfig.SERVER.healingBottleCooldown.get() * SharedConstants.TICKS_PER_SECOND);
        }
        player.awardStat(Stats.ITEM_USED.get(this));
        player.gameEvent(GameEvent.DRINK);
        if (player.getAbilities().instabuild) return bottle;
        return ItemUtils.createFilledResult(bottle, player, new ItemStack(Items.GLASS_BOTTLE));
    }

    private static void restore(ServerPlayer player) {
        double share = ZeroConfig.SERVER.healingBottleRestores.get();
        heal(player, (float) (player.getMaxHealth() * share));
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        if (data == null || !data.getStatus().isHasCreatedCharacter() || BabaReviveService.isHealingBlocked(data)) return;
        data.getResources().addEnergy((float) (data.getMaxEnergy() * share));
        data.getResources().addStamina((float) (data.getMaxStamina() * share));
        StatsDeltaSync.markDirty(player);
    }

    private static void heal(ServerPlayer player, float health) {
        PassiveEventHandler.suppressHealingBonus = true;
        try {
            player.heal(health);
        } finally {
            PassiveEventHandler.suppressHealingBonus = false;
        }
    }

    @Override
    public void appendHoverText(ItemStack bottle, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatableWithFallback("item.dmzzero.healing_liquid_bottle.tip",
                "Restores %s%% of your health, ki and stamina.", percent()).withStyle(ChatFormatting.GRAY));
    }
}

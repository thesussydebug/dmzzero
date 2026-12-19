package com.dmzzero.chamber;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.diary.DiaryCommand;
import com.dmzzero.potential.UltraTp;
import com.dragonminez.common.events.DMZEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class ChamberVisits {
    private static final String ROOT = "dmzzero";
    private static final String KEY = "chamberVisit";
    private static final int CHECK_EVERY = 20;
    private static int summaries;

    private ChamberVisits() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.tickCount % CHECK_EVERY != 0) return;
        check(p, ChamberDepths.inChamber(p) && !p.isSpectator(), CHECK_EVERY);
    }

    public static void check(ServerPlayer p, boolean inside, int ticks) {
        CompoundTag visit = visit(p);
        if (inside) {
            visit.putLong("ticks", visit.getLong("ticks") + ticks);
            if (ZeroConfig.SERVER.chamberDepths.get()) visit.putInt("deepest", Math.max(visit.getInt("deepest"), ChamberDepths.zoneOf(p)));
            store(p, visit);
        } else if (visit.contains("ticks")) {
            store(p, null);
            if (ZeroConfig.SERVER.chamberSummary.get()) {
                summaries++;
                p.sendSystemMessage(summary(visit.getLong("ticks"), visit.getLong("tp"), visit.getInt("deepest")).withStyle(ChatFormatting.AQUA));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onTpGain(DMZEvent.TPGainEvent event) {
        if (!UltraTp.late() && event.getPlayer() instanceof ServerPlayer p) gained(p, event.getTpGain());
    }

    public static void gained(ServerPlayer p, int gain) {
        if (gain <= 0 || !ChamberDepths.inChamber(p)) return;
        CompoundTag visit = visit(p);
        if (!visit.contains("ticks")) return;
        visit.putLong("tp", Math.max(0, visit.getLong("tp")) + gain);
        store(p, visit);
    }

    static MutableComponent summary(long ticks, long tp, int deepest) {
        Component time = ChamberTime.time(ticks);
        String gained = DiaryCommand.number(tp);
        if (deepest <= 0) {
            return Component.translatableWithFallback("message.dmzzero.chamber.summary", "You leave the Time Chamber: %s inside, +%s TP.", time, gained);
        }
        return Component.translatableWithFallback("message.dmzzero.chamber.summary_deep",
                "You leave the Time Chamber: %s inside, +%s TP, as deep as depth zone %s.", time, gained, deepest);
    }

    private static CompoundTag visit(Player p) {
        return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getCompound(ROOT).getCompound(KEY);
    }

    private static void store(Player p, CompoundTag visit) {
        CompoundTag data = p.getPersistentData();
        CompoundTag persisted = data.getCompound(Player.PERSISTED_NBT_TAG);
        CompoundTag root = persisted.getCompound(ROOT);
        if (visit == null) root.remove(KEY);
        else root.put(KEY, visit);
        persisted.put(ROOT, root);
        data.put(Player.PERSISTED_NBT_TAG, persisted);
    }

    public static int summaries() {
        return summaries;
    }
}

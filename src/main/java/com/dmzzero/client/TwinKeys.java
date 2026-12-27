package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.network.TwinJoinC2S;
import com.dmzzero.network.TwinChannel;
import com.dragonminez.client.events.DMZClientEvent;
import com.dragonminez.client.util.KeyBinds;
import com.dragonminez.common.network.C2S.TechniqueChargeC2S;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.techniques.Techniques;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Arrays;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class TwinKeys {
    private static final int BAR = 4;
    private static final int NONE = -1;
    private static final int LOST_RELEASE = 10;
    private static final boolean[] DOWN = new boolean[Techniques.SLOT_COUNT];
    private static final boolean[] TAPPED = new boolean[Techniques.SLOT_COUNT];
    private static int asked = NONE;
    private static boolean started;
    private static int released;

    private TwinKeys() {
    }

    @SubscribeEvent
    public static void onCast(DMZClientEvent.KiAttackCast event) {
        asked = event.getSlot();
        started = false;
        released = 0;
        Arrays.fill(TAPPED, false);
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        StatsData stats = KiBlastKeys.stats();
        boolean joining = stats != null && CombinePicks.joining(), charging = joining && stats.getTechniques().isTechniqueCharging();
        if (!joining || started && !charging) asked = NONE;
        started = charging;
        if (!charging && !holding()) {
            forgetTaps();
            return;
        }
        noteTaps();
        if (!charging) return;
        if (stats.getTechniques().getTechniqueChargePercent() > 0) sendTaps(stats.getTechniques());
        repeatRelease(stats.getTechniques());
    }

    private static boolean holding() {
        return asked != NONE && down(asked);
    }

    private static void forgetTaps() {
        Arrays.fill(DOWN, false);
        Arrays.fill(TAPPED, false);
    }

    private static void repeatRelease(Techniques techniques) {
        released = asked == NONE || down(asked) || other(techniques, asked) ? 0 : released + 1;
        if (released == LOST_RELEASE) NetworkHandler.sendToServer(TechniqueChargeC2S.setHolding(false));
    }

    private static void noteTaps() {
        for (int slot = 0; slot < DOWN.length; slot++) {
            boolean down = down(slot);
            if (down && !DOWN[slot]) TAPPED[slot] = true;
            DOWN[slot] = down;
        }
    }

    private static void sendTaps(Techniques techniques) {
        for (int slot = 0; slot < TAPPED.length; slot++) {
            if (TAPPED[slot] && other(techniques, slot)) TwinChannel.CHANNEL.sendToServer(new TwinJoinC2S(slot));
            TAPPED[slot] = false;
        }
    }

    private static boolean down(int slot) {
        KeyMapping[] slots = KeyBinds.TECHNIQUE_SLOTS;
        return KiBlastKeys.presses(slots[slot]) || !otherBar(slot) && KeyBinds.isChordDown(slots[slot]);
    }

    static boolean otherBar(int slot) {
        KeyModifier first = KeyBinds.TECHNIQUE_SLOTS[0].getKeyModifier(), second = KeyBinds.TECHNIQUE_SLOTS[BAR].getKeyModifier();
        return slot < BAR && second != first && KeyBinds.isBarModifierActive(second);
    }

    private static boolean other(Techniques techniques, int slot) {
        String id = techniques.getEquippedSlots()[slot];
        return id != null && !id.isEmpty() && !id.equals(techniques.getChargingTechniqueId());
    }
}

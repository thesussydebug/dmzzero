package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.compat.DmzUltra;
import com.dmzzero.network.ZeroNetwork;
import com.dragonminez.client.util.KeyBinds;
import com.dragonminez.common.network.C2S.UpdateStatC2S;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Status;
import com.dragonminez.common.stats.extras.ActionMode;
import com.dragonminez.common.stats.techniques.TechniqueDispatcher;
import com.dragonminez.common.util.TransformationsHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class UltraCharge {
    private static boolean wanted;

    private UltraCharge() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !DmzUltra.installed()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.getConnection() == null || !ZeroNetwork.CHANNEL.isRemotePresent(mc.getConnection().getConnection())) {
            wanted = false;
            return;
        }
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, player).orElse(null);
        boolean want = data != null && wants(mc, player, data);
        if (want && !data.getStatus().isActionCharging()) send(true);
        else if (wanted && !want) send(false);
        wanted = want;
    }

    private static boolean wants(Minecraft mc, LocalPlayer player, StatsData data) {
        Status status = data.getStatus();
        if (mc.screen != null || status.getSelectedAction() != ActionMode.FORM) return false;
        if (status.isStunned() || status.isSharingKi() || TechniqueDispatcher.isActionRestrictedKiAttack(player, data)) return false;
        return KeyBinds.isPhysicallyDown(KeyBinds.ACTION_KEY) || TransformationsHelper.shouldAutoChargeOozaru(player, data);
    }

    private static void send(boolean charging) {
        NetworkHandler.sendToServer(new UpdateStatC2S(UpdateStatC2S.StatAction.ACTION_CHARGE, charging));
    }
}

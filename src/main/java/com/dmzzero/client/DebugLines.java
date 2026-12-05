package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.chamber.ClientChamber;
import com.dmzzero.chamber.TimeLimit;
import com.dmzzero.impact.FirstMoment;
import com.dmzzero.light.AuraLightClient;
import com.dmzzero.potential.ClientPotential;
import com.dragonminez.client.render.shader.ClientGravityState;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.character.Character;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class DebugLines {
    private DebugLines() {
    }

    @SubscribeEvent
    public static void onDebugText(CustomizeGuiOverlayEvent.DebugText event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.options.renderDebug || !ZeroConfig.CLIENT.debugLines.get()) return;
        event.getLeft().addAll(lines(mc));
    }

    public static List<String> lines(Minecraft mc) {
        List<String> out = new ArrayList<>();
        out.add("");
        out.add("DMZ Zero " + version());
        out.add("Potential: " + ClientPotential.get());
        StatsData data = StatsProvider.get(StatsCapability.INSTANCE, mc.player).orElse(null);
        if (data != null && data.getStatus().isHasCreatedCharacter()) out.add("Form: " + form(data));
        float gravity = ClientGravityState.getNetGravity();
        out.add(gravity > 1f ? String.format(Locale.ROOT, "Gravity: %.1fx", gravity) : "Gravity: normal");
        if (ClientChamber.active()) out.add(chamber());
        out.add("Lights: " + AuraLightClient.sourceCount() + " (ki " + AuraLightClient.kiSourceCount() + ", lightning " + AuraLightClient.boltCount() + ")");
        return out;
    }

    private static String form(StatsData data) {
        Character c = data.getCharacter();
        if (!c.hasActiveForm() || "base".equalsIgnoreCase(c.getActiveForm())) return "base";
        String name = FirstMoment.formName(c.getRaceName(), c.getActiveFormGroup(), c.getActiveForm(), false).getString();
        double share = MasteryBar.share(data);
        return share < 0 ? name : String.format(Locale.ROOT, "%s, mastery %.0f%%", name, share * 100);
    }

    private static String chamber() {
        long left = ClientChamber.left();
        String time = left == TimeLimit.NO_LIMIT ? "no limit" : (left / 20) + " s left";
        return "Time Chamber: depth " + ClientChamber.zone() + ", " + time;
    }

    private static String version() {
        return ModList.get().getModContainerById(DMZZero.MOD_ID).map(m -> m.getModInfo().getVersion().toString()).orElse("?");
    }
}

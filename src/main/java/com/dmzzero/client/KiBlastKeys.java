package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.blast.BlastTap;
import com.dmzzero.blast.BlastBind;
import com.dmzzero.blast.BlastColor;
import com.dmzzero.network.KiBlastChannel;
import com.dmzzero.network.KiBlastLaserC2S;
import com.dragonminez.client.util.KeyBinds;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.techniques.TechniqueData;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class KiBlastKeys {
    private static final BlastBind BIND = new BlastBind();
    private static boolean laserAsked;

    private KiBlastKeys() {
    }

    static boolean on() {
        return ZeroConfig.CLIENT.kiBlast.get();
    }

    static boolean laserAllowed() {
        return reachesServer() && ZeroConfig.read(ZeroConfig.SERVER.kiBlastLaser, false);
    }

    @Nullable
    static StatsData stats() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player == null ? null : StatsProvider.get(StatsCapability.INSTANCE, mc.player).orElse(null);
    }

    @Nullable
    static TechniqueData technique(int slot) {
        StatsData stats = stats();
        if (stats == null || slot < 0) return null;
        String id = stats.getTechniques().getEquippedSlots()[slot];
        return id == null || id.isEmpty() ? null : stats.getTechniques().getUnlockedTechniques().get(id);
    }

    public static int inside(int aura) {
        return ownColors() ? BlastColor.or(ZeroConfig.CLIENT.kiBlastInside.get(), aura) : aura;
    }

    public static int edge(int aura) {
        return ownColors() ? BlastColor.or(ZeroConfig.CLIENT.kiBlastEdge.get(), aura) : aura;
    }

    private static boolean ownColors() {
        return on() && ZeroConfig.CLIENT.kiBlastOwnColors.get();
    }

    public static boolean useTechnique(boolean volley) {
        BIND.blast();
        int slot = volley ? ZeroConfig.CLIENT.kiBlastHold.get().slot() : ZeroConfig.CLIENT.kiBlastTap.get().slot();
        if (!on() || technique(slot) == null) return false;
        BIND.press(slot, volley);
        return true;
    }

    public static boolean takesEndOfShot() {
        return BIND.takesEndOfShot();
    }

    public static void beforeKeys() {
        BIND.beforeKeys(KeyBinds.SECOND_FUNCTION_KEY.isDown() && Minecraft.getInstance().options.keyUse.isDown());
    }

    public static boolean presses(KeyMapping key) {
        return BIND.presses(Arrays.asList(KeyBinds.TECHNIQUE_SLOTS).indexOf(key));
    }

    public static boolean pressing() {
        return BIND.pressing();
    }

    public static void afterKeys() {
        BIND.afterKeys();
    }

    private static boolean reachesServer() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getConnection() != null && KiBlastChannel.CHANNEL.isRemotePresent(mc.getConnection().getConnection());
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || Minecraft.getInstance().player == null) return;
        boolean laser = on() && ZeroConfig.CLIENT.kiBlastTap.get() == BlastTap.LASER;
        if (laser == laserAsked || !reachesServer()) return;
        laserAsked = laser;
        KiBlastChannel.CHANNEL.sendToServer(new KiBlastLaserC2S(laser));
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        BIND.reset();
        laserAsked = false;
    }
}

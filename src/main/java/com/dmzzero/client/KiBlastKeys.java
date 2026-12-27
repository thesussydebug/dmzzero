package com.dmzzero.client;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.blast.BlastBind;
import com.dmzzero.blast.BlastColor;
import com.dmzzero.blast.BlastHold;
import com.dmzzero.blast.BlastShot;
import com.dmzzero.blast.BlastStyle;
import com.dmzzero.blast.KiBlastCharge;
import com.dmzzero.network.KiBlastChannel;
import com.dmzzero.mixin.client.KiBlastC2SAccess;
import com.dmzzero.network.KiBlastChargeC2S;
import com.dmzzero.network.KiBlastShotC2S;
import com.dmzzero.network.KiBlastTargetsC2S;
import com.dragonminez.client.util.KeyBinds;
import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import com.dragonminez.common.network.C2S.KiBlastC2S;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.stats.techniques.TechniqueData;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID, value = Dist.CLIENT)
public final class KiBlastKeys {
    private static final BlastBind BIND = new BlastBind();
    private static BlastShot shotAsked = BlastShot.BALL;
    private static final double HELD_REACH = 4;
    private static boolean charging;
    private static boolean targeting;
    private static boolean endHeld;
    private static boolean ballSeen;

    private KiBlastKeys() {
    }

    static boolean on() {
        return ZeroConfig.CLIENT.kiBlast.get();
    }

    static boolean laserAllowed() {
        return reachesServer() && ZeroConfig.read(ZeroConfig.SERVER.kiBlastLaser, false);
    }

    static boolean spreadAllowed() {
        return reachesServer() && ZeroConfig.read(ZeroConfig.SERVER.kiBlastSpread, false);
    }

    static boolean chainAllowed() {
        return reachesServer() && ZeroConfig.serverHas(ZeroConfig.SERVER.kiBlastChain) && ZeroConfig.read(ZeroConfig.SERVER.kiBlastChain, false);
    }

    static boolean chargeAllowed() {
        return reachesServer() && ZeroConfig.read(ZeroConfig.SERVER.kiBlastCharged, false);
    }

    static boolean targetsAllowed() {
        return reachesServer() && ZeroConfig.serverHas(ZeroConfig.SERVER.kiBlastTargets) && ZeroConfig.read(ZeroConfig.SERVER.kiBlastTargets, false);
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
        BlastStyle style = KiBlastForms.current();
        return on() && style.ownColors() ? BlastColor.or(style.inside(), aura) : aura;
    }

    public static int edge(int aura) {
        BlastStyle style = KiBlastForms.current();
        return on() && style.ownColors() ? BlastColor.or(style.edge(), aura) : aura;
    }

    public static boolean useTechnique(boolean volley) {
        BIND.blast();
        BlastStyle style = KiBlastForms.current();
        int slot = volley ? style.hold().slot() : style.tap().slot();
        if (!on() || technique(slot) == null) return false;
        BIND.press(slot, volley);
        return true;
    }

    public static boolean takesShot(KiBlastC2S shot) {
        KiBlastC2SAccess sent = (KiBlastC2SAccess) shot;
        if (useTechnique(sent.dmzzero$volley())) return true;
        if (!sent.dmzzero$volley() || !on()) return false;
        BlastHold hold = KiBlastForms.current().hold();
        if (hold == BlastHold.CHARGED && chargeAllowed()) {
            charging = true;
            KiBlastChannel.CHANNEL.sendToServer(new KiBlastChargeC2S(true));
        } else if (hold == BlastHold.TARGETS && targetsAllowed()) {
            targeting = true;
            KiBlastChannel.CHANNEL.sendToServer(new KiBlastTargetsC2S(true));
        } else {
            return false;
        }
        NetworkHandler.sendToServer(new KiBlastC2S(true, false, sent.dmzzero$colorMain(), sent.dmzzero$colorBorder()));
        return true;
    }

    static boolean charging() {
        return charging;
    }

    static boolean targeting() {
        return targeting;
    }

    public static boolean takesEndOfShot() {
        if (charging || targeting) {
            endHeld = true;
            return true;
        }
        return BIND.takesEndOfShot();
    }

    public static void beforeKeys() {
        boolean chordDown = KeyBinds.SECOND_FUNCTION_KEY.isDown() && Minecraft.getInstance().options.keyUse.isDown();
        BIND.beforeKeys(chordDown);
        if (charging && !chordDown) {
            charging = false;
            if (reachesServer()) KiBlastChannel.CHANNEL.sendToServer(new KiBlastChargeC2S(false));
            endShot();
        }
        if (targeting && !chordDown) {
            targeting = false;
            if (reachesServer()) KiBlastChannel.CHANNEL.sendToServer(new KiBlastTargetsC2S(false));
            endShot();
        }
    }

    public static boolean presses(KeyMapping key) {
        return BIND.presses(slotOf(key));
    }

    public static boolean slotDown(KeyMapping key) {
        return presses(key) || KeyBinds.isChordDown(key) && !refuses(slotOf(key));
    }

    private static int slotOf(KeyMapping key) {
        return Arrays.asList(KeyBinds.TECHNIQUE_SLOTS).indexOf(key);
    }

    private static boolean refuses(int slot) {
        Player player = Minecraft.getInstance().player;
        if (!charging || player == null || TwinKeys.otherBar(slot) || !(technique(slot) instanceof KiAttackData) || !holdsBall(player)) return false;
        player.displayClientMessage(KiBlastCharge.handsFull(), true);
        return true;
    }

    private static boolean holdsBall(Player player) {
        return heldBalls(player).stream().anyMatch(b -> player.getUUID().equals(b.getOwnerUUID()));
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

    private static void endShot() {
        if (endHeld) NetworkHandler.sendToServer(new KiBlastC2S(false, 0, 0));
        endHeld = false;
        ballSeen = false;
    }

    static List<KiBlastEntity> heldBalls(Player player) {
        return player.level().getEntitiesOfClass(KiBlastEntity.class, player.getBoundingBox().inflate(HELD_REACH),
                b -> !b.isFiring() && (player.getUUID().equals(b.getOwnerUUID()) || b.distanceToSqr(player) < HELD_REACH * HELD_REACH));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.player == null) return;
        if (charging && endHeld) {
            if (!heldBalls(mc.player).isEmpty()) ballSeen = true;
            else if (ballSeen) endShot();
        }
        BlastShot shot = tapped();
        if (shot == shotAsked || !reachesServer()) return;
        shotAsked = shot;
        KiBlastChannel.CHANNEL.sendToServer(new KiBlastShotC2S(shot));
    }

    private static BlastShot tapped() {
        BlastShot shot = on() ? BlastShot.of(KiBlastForms.current().tap()) : BlastShot.BALL;
        return shot == BlastShot.CHAIN && !chainAllowed() ? BlastShot.BALL : shot;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        BIND.reset();
        shotAsked = BlastShot.BALL;
        charging = false;
        targeting = false;
        endHeld = false;
        ballSeen = false;
    }
}

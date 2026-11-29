package com.dmzzero.stand;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

// crouch-click an armor stand with an empty hand and it strikes the next pose; a click on its legs goes back one. past the
// last it stands as it did before. vanilla saves and syncs the angles, so only how it stood before is kept here
@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class ArmorStandPoses {
    // on a posed stand: its angles from before, and whether its arms showed
    private static final String BEFORE = "dmzzero_pose_before";
    private static final String ARMS = "Arms";
    // the share of a stand's height its legs take up
    private static final double LEGS = 0.45;
    private static Boolean testOn;

    private ArmorStandPoses() {
    }

    /** Self-test only: on or off in memory, since Forge reloads a written server.toml mid-test. Null goes back to the config. */
    public static void setTestOn(Boolean on) {
        testOn = on;
    }

    // low, so a claim mod that cancels the click has already done it
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onInteract(PlayerInteractEvent.EntityInteractSpecific event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof ArmorStand stand)) return;
        if (event.getHand() != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || !player.getMainHandItem().isEmpty()) return;
        if (!pose(player, stand, onLegs(stand, event.getLocalPos()))) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    private static boolean onLegs(ArmorStand stand, Vec3 clicked) {
        return clicked.y < stand.getBbHeight() * LEGS;
    }

    /** Puts the stand in its next pose, or with {@code back} the one before. False when this player may not pose it. */
    public static boolean pose(ServerPlayer player, ArmorStand stand, boolean back) {
        if (!on() || !mayPose(player, stand)) return false;
        List<StandPose> cycle = StandPose.cycle(ZeroConfig.SERVER.standFusionPoses.get(), ZeroConfig.SERVER.standGinyuPoses.get());
        StandAngles angles = StandAngles.of(stand);
        StandPose now = StandPose.matching(angles);
        int next = StandPose.step(now == null ? -1 : cycle.indexOf(now), cycle.size(), back);
        if (next < 0) {
            restore(stand);
        } else {
            if (now == null) keep(stand, angles);
            cycle.get(next).angles().applyTo(stand);
            stand.setShowArms(true);
        }
        ServerLevel level = player.serverLevel();
        level.playSound(null, stand.blockPosition(), SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.8f, 0.9f);
        level.gameEvent(GameEvent.ENTITY_INTERACT, stand.position(), GameEvent.Context.of(player));
        player.displayClientMessage(line(cycle, next, now == null).withStyle(ChatFormatting.GRAY), true);
        return true;
    }

    private static boolean on() {
        return testOn != null ? testOn : ZeroConfig.SERVER.standPoses.get();
    }

    private static boolean mayPose(ServerPlayer player, ArmorStand stand) {
        return player.mayBuild() && !player.isSpectator() && player.serverLevel().mayInteract(player, stand.blockPosition())
                && !stand.isMarker() && !stand.isInvisible() && !stand.isInvulnerable() && !locked(stand);
    }

    // a map maker's stand whose equipment nobody may touch. vanilla keeps that private, so it's read from what the stand saves
    private static boolean locked(ArmorStand stand) {
        CompoundTag saved = new CompoundTag();
        stand.addAdditionalSaveData(saved);
        return saved.getInt("DisabledSlots") != 0;
    }

    private static void keep(ArmorStand stand, StandAngles angles) {
        CompoundTag before = angles.save();
        before.putBoolean(ARMS, stand.isShowArms());
        stand.getPersistentData().put(BEFORE, before);
    }

    private static void restore(ArmorStand stand) {
        CompoundTag before = stand.getPersistentData().getCompound(BEFORE);
        StandAngles.load(before).applyTo(stand);
        // vanilla only hands back what a stand holds while its arms show
        boolean holds = !stand.getMainHandItem().isEmpty() || !stand.getOffhandItem().isEmpty();
        stand.setShowArms(holds || before.getBoolean(ARMS));
        stand.getPersistentData().remove(BEFORE);
    }

    private static MutableComponent line(List<StandPose> cycle, int next, boolean first) {
        if (next < 0) return Component.translatableWithFallback("message.dmzzero.stand.before", "Back to how it stood before");
        Component title = cycle.get(next).title();
        return first
                ? Component.translatableWithFallback("message.dmzzero.stand.first", "%s (%s of %s). Click the legs to go back.", title, next + 1, cycle.size())
                : Component.translatableWithFallback("message.dmzzero.stand.pose", "%s (%s of %s)", title, next + 1, cycle.size());
    }
}

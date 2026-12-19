package com.dmzzero.moon;

import com.dmzzero.DMZZero;
import com.dmzzero.ZeroConfig;
import com.dmzzero.ZeroWishes;
import com.dmzzero.beam.BeamMath.V;
import com.dmzzero.command.ZeroCommand;
import com.dmzzero.compat.DmzPlus;
import com.dmzzero.network.ImpactPulseS2C;
import com.dmzzero.network.MoonS2C;
import com.dmzzero.network.MoonSpotS2C;
import com.dmzzero.network.ZeroNetwork;
import com.dmzzero.status.TickCost;
import com.dragonminez.common.init.entities.ki.KiBlastEntity;
import com.dragonminez.common.config.FormConfig;
import com.dragonminez.common.events.DMZEvent;
import com.dragonminez.common.network.NetworkHandler;
import com.dragonminez.common.network.S2C.StatsSyncS2C;
import com.dragonminez.common.stats.StatsCapability;
import com.dragonminez.common.stats.StatsData;
import com.dragonminez.common.stats.StatsProvider;
import com.dragonminez.common.stats.techniques.KiAttackData;
import com.dragonminez.common.util.TransformationsHelper;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DMZZero.MOD_ID)
public final class Moon {
    private static final int COST = TickCost.id("world.moon");
    private static final int SKY_STEPS = 512;
    private static int destroyed;
    private static Boolean testWithPlus;

    private Moon() {
    }

    @SubscribeEvent
    public static void onKiFire(DMZEvent.KiAttackFireEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer p)) return;
        KiAttackData data = event.getKiAttack();
        if (data == null || data.getKiType() == null || !MoonMath.destroys(data.getKiType().name())) return;
        if (!FakeMoons.hit(p) && destroyable()) tryHit(p, p.getLookAngle());
    }

    public static void setTestWithPlus(Boolean on) {
        testWithPlus = on;
    }

    public static boolean destroyable() {
        boolean withPlus = testWithPlus != null ? testWithPlus : ZeroConfig.SERVER.moonWithPlus.get();
        return MoonMath.destroyable(ZeroConfig.SERVER.moonDestroyable.get(), DmzPlus.drawsMoon() && !DmzPlus.sharesMoon(), withPlus);
    }

    public static boolean tryHit(ServerPlayer p, Vec3 aim) {
        ServerLevel level = p.serverLevel();
        if (!MoonState.hasMoon(level) || MoonSave.get(level).gone() || !MoonMath.shows(level.getMoonPhase())) return false;
        if (!aimed(level, p.getEyePosition(), aim)) return false;
        if (!openSky(level, p.getEyePosition(), aim.normalize())) return false;
        return destroy(level, p.getGameProfile().getName());
    }

    private static boolean aimed(ServerLevel level, Vec3 eye, Vec3 aim) {
        V dir = new V(aim.x, aim.y, aim.z);
        MoonSpot spot = DmzPlus.moonSpot(level, eye);
        return spot != null ? MoonMath.hit(dir, spot) : MoonMath.hit(dir, level.getTimeOfDay(1f));
    }

    static boolean openSky(ServerLevel level, Vec3 from, Vec3 dir) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 1; i <= SKY_STEPS; i++) {
            pos.set(from.x + dir.x * i, from.y + dir.y * i, from.z + dir.z * i);
            if (pos.getY() >= level.getMaxBuildHeight() || !level.isLoaded(pos)) return true;
            if (pos.getY() >= level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ())) continue;
            if (level.getBlockState(pos).blocksMotion()) return false;
        }
        return true;
    }

    public static boolean destroy(ServerLevel level, String by) {
        MoonSave save = MoonSave.get(level);
        save.destroy(MoonMath.returnsAt(level.getGameTime(), ZeroConfig.SERVER.moonReturnDays.get()), by);
        if (!DmzPlus.destroyMoon(level)) {
            save.restore();
            return false;
        }
        destroyed++;
        boolean revert = ZeroConfig.SERVER.moonRevertsOozaru.get();
        Component told = Component.translatableWithFallback("dmzzero.moon.destroyed", "%s destroyed the moon!", by).withStyle(ChatFormatting.GOLD);
        for (ServerPlayer pl : level.players()) {
            ZeroNetwork.send(pl, new MoonS2C(true, true));
            pl.sendSystemMessage(told);
            if (level.canSeeSky(pl.blockPosition())) {
                ZeroNetwork.send(pl, new ImpactPulseS2C(pl.getX(), pl.getY(), pl.getZ(), 0.35f, 64f, 0xE8EEFF, 0.5f, 0.05f));
                pl.playNotifySound(SoundEvents.GENERIC_EXPLODE, SoundSource.AMBIENT, 0.8f, 0.5f);
            }
            if (revert) shrink(pl);
        }
        DMZZero.LOG.info("[DMZ Zero] {} destroyed the moon in {}", by, level.dimension().location());
        MoonWish.update();
        return true;
    }

    static Component back() {
        return Component.translatableWithFallback("dmzzero.moon.back", "The moon is back in the sky.").withStyle(ChatFormatting.AQUA);
    }

    public static void restore(ServerLevel level) {
        MoonSave.get(level).restore();
        DmzPlus.restoreMoon(level);
        Component told = back();
        for (ServerPlayer pl : level.players()) {
            ZeroNetwork.send(pl, new MoonS2C(false, false));
            pl.sendSystemMessage(told);
        }
        MoonWish.update();
    }

    public static boolean shrink(ServerPlayer pl) {
        if (!MoonState.gone(pl.serverLevel())) return false;
        return shrinkBack(pl, Component.translatableWithFallback("dmzzero.moon.shrink", "Without the moon, you shrink back to normal."));
    }

    static boolean shrinkBack(ServerPlayer pl, MutableComponent told) {
        StatsData d = StatsProvider.get(StatsCapability.INSTANCE, pl).orElse(null);
        if (d == null || !oozaru(d.getCharacter().getActiveFormData())) return false;
        KiBlastEntity kept = FakeMoons.nearest(pl);
        if (kept != null) {
            FakeMoons.tag(pl, kept);
            return false;
        }
        if (!TransformationsHelper.revertToBaseForm(pl, d)) return false;
        NetworkHandler.sendToTrackingEntityAndSelf(new StatsSyncS2C(pl), pl);
        pl.sendSystemMessage(told.withStyle(ChatFormatting.GRAY));
        return true;
    }

    static boolean oozaru(FormConfig.FormData form) {
        return form != null && MoonMath.oozaru(form.getName());
    }

    static boolean oozaru(ServerPlayer pl) {
        StatsData d = StatsProvider.get(StatsCapability.INSTANCE, pl).orElse(null);
        return d != null && oozaru(d.getCharacter().getActiveFormData());
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        long start = TickCost.start();
        levelTick(event);
        TickCost.add(COST, start);
    }

    private static void levelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (level.getGameTime() % 20 != 0 || !MoonState.hasMoon(level)) return;
        tickReturn(level);
        Sunrise.tick(level);
        sendSpots(level);
    }

    private static void sendSpots(ServerLevel level) {
        if (!DmzPlus.sharesMoon(level) || !MoonLook.moonOnly() || !level.isNight() || MoonSave.get(level).gone()) return;
        for (ServerPlayer p : level.players()) ZeroNetwork.send(p, MoonSpotS2C.of(DmzPlus.moonSpot(level, p.getEyePosition())));
    }

    public static void plusChanged(MinecraftServer server, boolean gone) {
        ServerLevel level = server.overworld();
        if (!MoonState.hasMoon(level) || MoonSave.get(level).gone() == gone) return;
        if (gone) destroy(level, DmzPlus.NAME);
        else restore(level);
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ServerLevel level = event.getServer().getLevel(Level.OVERWORLD);
        if (level == null || !MoonState.hasMoon(level) || !DmzPlus.sharesMoon(level)) return;
        boolean plusGone = DmzPlus.moonDestroyed(event.getServer());
        if (plusGone && !MoonSave.get(level).gone()) destroy(level, DmzPlus.NAME);
        else if (!plusGone && MoonSave.get(level).gone() && !DmzPlus.destroyMoon(level)) restore(level);
    }

    public static boolean tickReturn(ServerLevel level) {
        MoonSave s = MoonSave.get(level);
        if (!s.gone() || !MoonMath.returnsByItself(level.getGameTime(), s.returnsAt(), ZeroConfig.SERVER.moonOnlyByWish.get())) return false;
        restore(level);
        return true;
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) arrive(p);
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) arrive(p);
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) arrive(p);
    }

    private static void arrive(ServerPlayer p) {
        sync(p);
        if (ZeroConfig.SERVER.moonRevertsOozaru.get() && !FakeMoons.keeps(p)) shrink(p);
    }

    public static void sync(ServerPlayer p) {
        ZeroNetwork.send(p, new MoonS2C(MoonState.gone(p.serverLevel()), false));
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(ZeroCommand.root()
                .then(ZeroCommand.MOON.node()
                        .executes(ctx -> status(ctx.getSource()))
                        .then(Commands.literal("destroy")
                                .requires(ZeroCommand.MOON_OPS::allowed)
                                .executes(ctx -> destroyCommand(ctx.getSource())))
                        .then(Commands.literal("restore")
                                .requires(ZeroCommand.MOON_OPS::allowed)
                                .executes(ctx -> restoreCommand(ctx.getSource())))
                        .then(Commands.literal("wish")
                                .requires(ZeroCommand.MOON_OPS::allowed)
                                .executes(ctx -> MoonWish.grant(ctx.getSource())))));
    }

    private static int status(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        if (!MoonState.hasMoon(level)) {
            src.sendFailure(Component.translatableWithFallback("dmzzero.moon.status.none", "There's no moon in this sky."));
            return 0;
        }
        MoonSave s = MoonSave.get(level);
        Component line = s.gone() ? goneLine(level, s) : Component.translatableWithFallback("dmzzero.moon.status.up", "The moon is in the sky.");
        src.sendSuccess(() -> line, false);
        return 1;
    }

    private static Component goneLine(ServerLevel level, MoonSave s) {
        if (!ZeroConfig.SERVER.moonOnlyByWish.get()) {
            return Component.translatableWithFallback("dmzzero.moon.status.gone", "The moon is gone, destroyed by %s. It comes back in %s min.",
                    s.by(), MoonMath.minutesLeft(level.getGameTime(), s.returnsAt()));
        }
        return ZeroConfig.SERVER.moonWish.get() && ZeroWishes.offered(MoonWish.NAME)
                ? Component.translatableWithFallback("dmzzero.moon.status.wish", "The moon is gone, destroyed by %s. Only a wish to a dragon brings it back.", s.by())
                : Component.translatableWithFallback("dmzzero.moon.status.op", "The moon is gone, destroyed by %s. Only an op can bring it back.", s.by());
    }

    private static int destroyCommand(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        if (!MoonState.hasMoon(level)) {
            src.sendFailure(Component.translatableWithFallback("dmzzero.moon.status.none", "There's no moon in this sky."));
            return 0;
        }
        if (MoonSave.get(level).gone()) {
            src.sendFailure(Component.translatableWithFallback("dmzzero.moon.already", "The moon is already gone."));
            return 0;
        }
        if (destroy(level, src.getTextName())) return 1;
        src.sendFailure(Component.translatableWithFallback("dmzzero.moon.protected", "DragonMine Z Plus protects the Moon on this server."));
        return 0;
    }

    private static int restoreCommand(CommandSourceStack src) {
        ServerLevel level = src.getLevel();
        if (!MoonState.hasMoon(level)) {
            src.sendFailure(Component.translatableWithFallback("dmzzero.moon.status.none", "There's no moon in this sky."));
            return 0;
        }
        if (!MoonSave.get(level).gone()) {
            src.sendFailure(Component.translatableWithFallback("dmzzero.moon.notgone", "The moon is already in the sky."));
            return 0;
        }
        restore(level);
        return 1;
    }

    public static int destroyedCount() {
        return destroyed;
    }
}

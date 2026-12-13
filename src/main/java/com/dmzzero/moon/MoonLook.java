package com.dmzzero.moon;

import com.dmzzero.ZeroConfig;
import com.dmzzero.beam.BeamMath.V;
import com.dmzzero.compat.DmzPlus;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class MoonLook {
    private static final double STRAIGHT_UP = 0.95;
    private static final int FULL = 0;

    private MoonLook() {
    }

    public static boolean anyMoon(Level level) {
        if (level == null || !MoonState.hasMoon(level)) return false;
        return ZeroConfig.read(ZeroConfig.SERVER.moonOozaruAnyMoon, false) && MoonMath.shows(level.getMoonPhase());
    }

    public static boolean byMoon(Player player) {
        Level level = player.level();
        if (!MoonState.hasMoon(level) || MoonState.gone(level) || !night(level)) return false;
        if (level.getMoonPhase() != FULL && !anyMoon(level)) return false;
        return moonOnly() ? lookingAt(player) : level.canSeeSky(player.blockPosition()) && player.getLookAngle().y > STRAIGHT_UP;
    }

    public static boolean night(Level level) {
        if (!level.isClientSide()) return level.isNight();
        return !level.dimensionType().hasFixedTime() && MoonMath.night(level.getTimeOfDay(1f), level.getRainLevel(1f), level.getThunderLevel(1f));
    }

    public static boolean moonOnly() {
        return degrees() > 0;
    }

    public static boolean lookingAt(Player player) {
        Level level = player.level();
        if (!MoonState.hasMoon(level) || !level.canSeeSky(player.blockPosition())) return false;
        Vec3 look = player.getLookAngle();
        V dir = new V(look.x, look.y, look.z);
        MoonSpot spot = plusSpot(player);
        return spot != null ? MoonMath.near(dir, spot, degrees()) : MoonMath.near(dir, level.getTimeOfDay(1f), degrees());
    }

    private static MoonSpot plusSpot(Player player) {
        if (player.level().isClientSide()) return MoonState.clientSpot();
        return player.level() instanceof ServerLevel level ? DmzPlus.moonSpot(level, player.getEyePosition()) : null;
    }

    private static double degrees() {
        return ZeroConfig.read(ZeroConfig.SERVER.moonOozaruLookDegrees, 0.0);
    }
}

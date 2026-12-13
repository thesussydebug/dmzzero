package com.dmzzero.compat;

import com.dmzzero.DMZZero;
import com.dmzzero.moon.MoonSpot;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

public final class DmzPlus {
    public static final String NAME = "DragonMine Z Plus";
    static final String MOD_ID = "dmzplus";
    private static final ArtifactVersion API = new DefaultArtifactVersion("2.7.0");
    private static final ArtifactVersion PARTS = new DefaultArtifactVersion("2.8.0");
    private static ArtifactVersion version;
    private static boolean versionRead;
    private static volatile boolean broken;

    private DmzPlus() {
    }

    public static boolean installed() {
        return ModList.get().isLoaded(MOD_ID);
    }

    public static boolean drawsMoon() {
        if (!installed()) return false;
        if (broken || !hasParts(version())) return true;
        try {
            return PlusMoon.spaceOn();
        } catch (LinkageError | RuntimeException e) {
            broke(e);
            return true;
        }
    }

    public static String state() {
        if (!installed()) return "absent";
        if (!hasApi(version())) return "older";
        boolean shared = sharesMoon();
        return broken ? "broken" : shared ? "on" : "spaceOff";
    }

    public static boolean sharesMoon() {
        return hasApi(version()) && !broken && drawsMoon();
    }

    public static boolean sharesMoon(ServerLevel level) {
        return level.dimension() == Level.OVERWORLD && level.getServer().isSameThread() && sharesMoon();
    }

    static boolean hasApi(ArtifactVersion v) {
        return v != null && v.compareTo(API) >= 0;
    }

    static boolean hasParts(ArtifactVersion v) {
        return v != null && v.compareTo(PARTS) >= 0;
    }

    private static ArtifactVersion version() {
        if (!versionRead) {
            version = installed() ? ModList.get().getModContainerById(MOD_ID).map(c -> c.getModInfo().getVersion()).orElse(null) : null;
            versionRead = true;
        }
        return version;
    }

    public static void listen() {
        if (!hasApi(version())) return;
        try {
            PlusMoon.listen();
        } catch (LinkageError | RuntimeException e) {
            broke(e);
        }
    }

    public static boolean moonDestroyed(MinecraftServer server) {
        if (!sharesMoon()) return false;
        try {
            return PlusMoon.destroyed(server);
        } catch (LinkageError | RuntimeException e) {
            broke(e);
            return false;
        }
    }

    public static boolean destroyMoon(ServerLevel level) {
        if (!sharesMoon(level)) return true;
        try {
            return PlusMoon.destroyed(level.getServer()) || PlusMoon.destroy(level.getServer());
        } catch (LinkageError | RuntimeException e) {
            broke(e);
            return true;
        }
    }

    public static void restoreMoon(ServerLevel level) {
        if (!sharesMoon(level)) return;
        try {
            PlusMoon.restore(level.getServer());
        } catch (LinkageError | RuntimeException e) {
            broke(e);
        }
    }

    public static MoonSpot moonSpot(ServerLevel level, Vec3 eye) {
        if (!sharesMoon(level)) return null;
        try {
            return PlusMoon.spot(level, eye);
        } catch (LinkageError | RuntimeException e) {
            broke(e);
            return null;
        }
    }

    private static void broke(Throwable e) {
        if (broken) return;
        broken = true;
        DMZZero.LOG.warn("[DMZ Zero] DragonMine Z Plus's planet API didn't answer as expected, so the moon is no longer shared with Plus", e);
    }
}

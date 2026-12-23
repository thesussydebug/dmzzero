package com.dmzzero.compat;

import com.dmzzero.DMZZero;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.config.ConfigTracker;
import net.minecraftforge.fml.config.ModConfig;
import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

public final class DmzUltra {
    public static final String KEY_PREFIX = "key.dmzultra.";
    public static final String CHAMBER_KEY = KEY_PREFIX + "time_chamber";
    private static final String MOD_ID = "dmzultra";
    private static final String API = "com.dmzultra.api.UltraApi";
    private static final String CLIENT_FILE = "dmzultra-client.toml";
    private static final String STYLE = "look.uiStyle";
    private static final String GLASS = "glass";
    private static final ArtifactVersion V070 = new DefaultArtifactVersion("0.7.0");

    private DmzUltra() {
    }

    public static boolean installed() {
        ModList mods = ModList.get();
        return mods != null && mods.isLoaded(MOD_ID);
    }

    public static boolean hasChamberTraining() {
        return installedFrom070();
    }

    public static boolean hasPotential() {
        return installedFrom070();
    }

    public static boolean hasBeamClashes() {
        return installedFrom070();
    }

    public static boolean drawsGlass() {
        ModConfig config = ConfigTracker.INSTANCE.fileMap().get(CLIENT_FILE);
        return config != null && config.getConfigData() != null && GLASS.equals(config.getConfigData().<Object>get(STYLE));
    }

    public static boolean removeGrowthModifier(String id) {
        try {
            Object removed = Class.forName(API).getMethod("removeGrowthModifier", String.class).invoke(null, id);
            return Boolean.TRUE.equals(removed);
        } catch (ReflectiveOperationException | LinkageError e) {
            DMZZero.LOG.warn("Couldn't remove DMZ Ultra's growth modifier {}: {}", id, e.toString());
            return false;
        }
    }

    private static boolean installedFrom070() {
        return ModList.get().getModContainerById(MOD_ID)
                .map(mod -> isFrom070(mod.getModInfo().getVersion()))
                .orElse(false);
    }

    static boolean isFrom070(ArtifactVersion version) {
        return version.compareTo(V070) >= 0;
    }
}

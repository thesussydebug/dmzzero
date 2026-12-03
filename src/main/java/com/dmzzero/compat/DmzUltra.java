package com.dmzzero.compat;

import com.dmzzero.DMZZero;
import net.minecraftforge.fml.ModList;
import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

public final class DmzUltra {
    private static final String MOD_ID = "dmzultra";
    private static final String API = "com.dmzultra.api.UltraApi";
    private static final ArtifactVersion FIRST_WITH_TRAINING_AND_POTENTIAL = new DefaultArtifactVersion("0.7.0");

    private DmzUltra() {
    }

    public static boolean hasChamberTraining() {
        return installedFrom070();
    }

    public static boolean hasPotential() {
        return installedFrom070();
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
        return version.compareTo(FIRST_WITH_TRAINING_AND_POTENTIAL) >= 0;
    }
}

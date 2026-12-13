package com.dmzzero.status;

import com.dmzzero.DMZZero;
import net.minecraftforge.fml.CrashReportCallables;
import net.minecraftforge.fml.ModList;
import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

public final class GeckoCheck {
    static final ArtifactVersion FIXED = new DefaultArtifactVersion("4.8.5");
    static final String NOTE = "GeckoLib version 4.8.4 and older can cause a rare crash with Dragon Mine Z, please consider updating it.";
    private static final String MOD_ID = "geckolib";

    private GeckoCheck() {
    }

    public static void register() {
        if (!outdated(installed())) return;
        DMZZero.LOG.warn("[DMZ Zero] {}", NOTE);
        CrashReportCallables.registerCrashCallable("DMZ Zero", () -> NOTE);
    }

    public static String outdated() {
        ArtifactVersion v = installed();
        return outdated(v) ? v.toString() : null;
    }

    static boolean outdated(ArtifactVersion v) {
        return v != null && v.compareTo(FIXED) < 0;
    }

    private static ArtifactVersion installed() {
        return ModList.get().getModContainerById(MOD_ID).map(c -> c.getModInfo().getVersion()).orElse(null);
    }
}

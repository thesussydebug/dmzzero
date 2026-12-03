package com.dmzzero.sound;

public final class KiBall {
    private static final int MEDIUM = 1;
    private static final int SOKIDAN = 8;

    private KiBall() {
    }

    public static boolean keepsDmzSound(int renderType) {
        return renderType == MEDIUM || renderType == SOKIDAN;
    }
}

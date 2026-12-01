package com.dmzzero.backup;

public final class BackupMath {
    private static final long MINUTE = 60_000;

    private BackupMath() {
    }

    public static boolean due(long now, long last, int minutes) {
        return last > now || now - last >= minutes * MINUTE;
    }
}

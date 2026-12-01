package com.dmzzero.garden;

public final class HarvestSweep {
    private boolean held;
    private long last;

    public void picked(long pos) {
        held = true;
        last = pos;
    }

    public void released() {
        held = false;
    }

    public boolean lets(boolean ripe, long pos) {
        return !held || ripe && pos != last;
    }
}

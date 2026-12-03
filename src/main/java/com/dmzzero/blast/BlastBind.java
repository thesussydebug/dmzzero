package com.dmzzero.blast;

public final class BlastBind {
    private int slot = -1;
    private boolean held;
    private boolean endingShot;

    public void blast() {
        endingShot = false;
    }

    public void press(int slot, boolean held) {
        this.slot = slot;
        this.held = held;
        endingShot = true;
    }

    public void beforeKeys(boolean chordDown) {
        if (held && !chordDown) release();
    }

    public void afterKeys() {
        if (!held) release();
    }

    public boolean presses(int slot) {
        return slot >= 0 && slot == this.slot;
    }

    public boolean pressing() {
        return slot >= 0;
    }

    public boolean takesEndOfShot() {
        boolean takes = endingShot;
        endingShot = false;
        return takes;
    }

    public void reset() {
        release();
        endingShot = false;
    }

    private void release() {
        slot = -1;
        held = false;
    }
}

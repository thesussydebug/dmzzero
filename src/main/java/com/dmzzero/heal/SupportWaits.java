package com.dmzzero.heal;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

public final class SupportWaits {
    static final int MOST = 60;
    private final Long2IntOpenHashMap times = new Long2IntOpenHashMap();

    public boolean again(long pos) {
        return times.addTo(pos, 1) < MOST;
    }

    public void done(long pos) {
        if (!times.isEmpty()) times.remove(pos);
    }

    public void clear() {
        times.clear();
    }
}

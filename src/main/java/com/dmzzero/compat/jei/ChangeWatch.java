package com.dmzzero.compat.jei;

import java.util.Objects;

final class ChangeWatch {
    private Object last;

    boolean changed(Object now) {
        if (Objects.equals(last, now)) return false;
        last = now;
        return true;
    }

    void forget() {
        last = null;
    }
}

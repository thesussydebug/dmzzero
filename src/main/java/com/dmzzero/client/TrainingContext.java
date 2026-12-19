package com.dmzzero.client;

import com.dmzzero.chamber.Training;
import net.minecraftforge.client.settings.IKeyConflictContext;

final class TrainingContext implements IKeyConflictContext {
    private final IKeyConflictContext base;
    private final boolean zero;

    TrainingContext(IKeyConflictContext base, boolean zero) {
        this.base = base;
        this.zero = zero;
    }

    @Override
    public boolean isActive() {
        return base.isActive() && !idle();
    }

    boolean idle() {
        return Training.on() != zero;
    }

    @Override
    public boolean conflicts(IKeyConflictContext other) {
        if (other instanceof TrainingContext t) return t.zero == zero && base.conflicts(t.base);
        return base.conflicts(other);
    }
}

package com.dmzzero.blast;

public enum BlastHold implements BlastAttack {
    VOLLEY, CHARGED, TARGETS, SLOT_1, SLOT_2, SLOT_3, SLOT_4, SLOT_5, SLOT_6, SLOT_7, SLOT_8;

    @Override
    public int slot() {
        return Math.max(-1, ordinal() - SLOT_1.ordinal());
    }

    @Override
    public String english() {
        return switch (this) {
            case VOLLEY -> "Six-shot volley";
            case CHARGED -> "Charged ball";
            case TARGETS -> "Targets";
            default -> BlastAttack.english(slot());
        };
    }
}

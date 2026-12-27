package com.dmzzero.blast;

public enum BlastTap implements BlastAttack {
    BLAST, LASER, SPREAD, CHAIN, SLOT_1, SLOT_2, SLOT_3, SLOT_4, SLOT_5, SLOT_6, SLOT_7, SLOT_8;

    @Override
    public int slot() {
        return Math.max(-1, ordinal() - SLOT_1.ordinal());
    }

    @Override
    public String english() {
        return switch (this) {
            case BLAST -> "Ki Blast";
            case LASER -> "Ki Laser";
            case SPREAD -> "Spread shot";
            case CHAIN -> "Chain shot";
            default -> BlastAttack.english(slot());
        };
    }
}

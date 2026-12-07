package com.dmzzero.rival;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

import java.util.UUID;

public final class RivalData {
    private static final String ROOT = "dmzzero";
    private static final String RIVAL = "rival";
    private static final String ID = "id";
    private static final String NAME = "name";
    private static final String SINCE = "since";
    private static final String WINS = "wins";
    private static final String LOSSES = "losses";
    private static final String SETTLED = "settled";
    private static final String BONUS_AT = "bonusAt";
    private static final String SHADOW = "shadow";

    public enum Win {
        NOT_RIVAL,
        BONUS,
        SETTLED,
        COOLDOWN
    }

    private RivalData() {
    }

    private static CompoundTag rivalTag(CompoundTag persisted) {
        return persisted.getCompound(ROOT).getCompound(RIVAL);
    }

    private static void put(CompoundTag persisted, CompoundTag rival) {
        CompoundTag root = persisted.getCompound(ROOT);
        root.put(RIVAL, rival);
        persisted.put(ROOT, root);
    }

    private static boolean isCurrentRival(CompoundTag rival, UUID id) {
        return rival.hasUUID(ID) && rival.getUUID(ID).equals(id);
    }

    public static UUID rival(CompoundTag persisted) {
        CompoundTag r = rivalTag(persisted);
        return r.hasUUID(ID) ? r.getUUID(ID) : null;
    }

    public static String name(CompoundTag persisted) {
        return rivalTag(persisted).getString(NAME);
    }

    public static int wins(CompoundTag persisted) {
        return rivalTag(persisted).getInt(WINS);
    }

    public static int losses(CompoundTag persisted) {
        return rivalTag(persisted).getInt(LOSSES);
    }

    public static long since(CompoundTag persisted) {
        return rivalTag(persisted).getLong(SINCE);
    }

    public static boolean beatenBy(CompoundTag persisted, UUID winner, String winnerName, long nowMs) {
        CompoundTag r = rivalTag(persisted);
        boolean alreadyTheRival = isCurrentRival(r, winner);
        if (!alreadyTheRival) {
            r = keepBonusWait(r);
            r.putUUID(ID, winner);
            r.putLong(SINCE, nowMs);
        }
        r.putString(NAME, winnerName);
        r.putInt(LOSSES, r.getInt(LOSSES) + 1);
        r.putBoolean(SETTLED, false);
        put(persisted, r);
        boolean madeANewRival = !alreadyTheRival;
        return madeANewRival;
    }

    public static Win won(CompoundTag persisted, UUID loser, long nowMs, long cooldownMs) {
        CompoundTag r = rivalTag(persisted);
        if (!isCurrentRival(r, loser)) return Win.NOT_RIVAL;
        r.putInt(WINS, r.getInt(WINS) + 1);
        Win result;
        if (r.getBoolean(SETTLED)) {
            result = Win.SETTLED;
        } else if (r.contains(BONUS_AT) && nowMs - r.getLong(BONUS_AT) < cooldownMs) {
            result = Win.COOLDOWN;
        } else {
            r.putBoolean(SETTLED, true);
            r.putLong(BONUS_AT, nowMs);
            result = Win.BONUS;
        }
        put(persisted, r);
        return result;
    }

    public record Snapshot(double maxHealth, double defense, long battlePower, double melee, double ki, int aura, long at) {
        public Snapshot scaled(double f) {
            if (f == 1.0) return this;
            return new Snapshot(maxHealth * f, defense * f, Math.round(battlePower * f), melee * f, ki * f, aura, at);
        }

        CompoundTag save() {
            CompoundTag t = new CompoundTag();
            t.putDouble("maxHealth", maxHealth);
            t.putDouble("defense", defense);
            t.putLong("bp", battlePower);
            t.putDouble("melee", melee);
            t.putDouble("ki", ki);
            t.putInt("aura", aura);
            t.putLong("at", at);
            return t;
        }

        static Snapshot load(CompoundTag t) {
            return new Snapshot(t.getDouble("maxHealth"), t.getDouble("defense"), t.getLong("bp"),
                    t.getDouble("melee"), t.getDouble("ki"), t.getInt("aura"), t.getLong("at"));
        }
    }

    public static Snapshot snapshot(CompoundTag persisted) {
        CompoundTag r = rivalTag(persisted);
        return r.contains(SHADOW) ? Snapshot.load(r.getCompound(SHADOW)) : null;
    }

    public static boolean snapshot(CompoundTag persisted, UUID of, Snapshot s) {
        CompoundTag r = rivalTag(persisted);
        if (!isCurrentRival(r, of)) return false;
        r.put(SHADOW, s.save());
        put(persisted, r);
        return true;
    }

    public static void clear(CompoundTag persisted) {
        CompoundTag kept = keepBonusWait(rivalTag(persisted));
        CompoundTag root = persisted.getCompound(ROOT);
        if (kept.isEmpty()) root.remove(RIVAL);
        else root.put(RIVAL, kept);
        persisted.put(ROOT, root);
    }

    private static CompoundTag keepBonusWait(CompoundTag rival) {
        CompoundTag kept = new CompoundTag();
        if (rival.contains(BONUS_AT)) kept.putLong(BONUS_AT, rival.getLong(BONUS_AT));
        return kept;
    }

    public static CompoundTag persisted(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
    }

    public static void save(Player player, CompoundTag persisted) {
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
    }
}

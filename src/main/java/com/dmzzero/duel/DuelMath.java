package com.dmzzero.duel;

import net.minecraft.nbt.CompoundTag;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// the rules of a duel, without the world around it
public final class DuelMath {
    public static final int COUNTDOWN = Countdown.TICKS;
    public static final int OUTSIDE_LIMIT = 100;
    public static final int CHALLENGE_TICKS = 1200;
    private static final String ROOT = "dmzzero";
    private static final String DUELS = "duels";
    private static final String OPTED_OUT = "noDuels";

    public enum Phase {COUNTDOWN, FIGHTING}

    public enum Reason {KNOCKDOWN, LEFT_RING, LOGGED_OUT, TIME}

    public enum Result {WIN, LOSS, DRAW}

    public record Outcome(UUID winner, UUID loser, Reason reason) {
        public boolean draw() {
            return winner == null;
        }
    }

    private DuelMath() {
    }

    // a cylinder as tall as it is wide, so flying off counts as leaving
    public static boolean inRing(double dx, double dy, double dz, double radius) {
        return dx * dx + dz * dz <= radius * radius && Math.abs(dy) <= radius;
    }

    public static final class Duel {
        public final UUID a;
        public final UUID b;
        public final long start;
        private final int limit;
        private final int outsideLimit;
        private final long[] outsideSince = {-1, -1};
        private final Countdown countdown;

        public Duel(UUID a, UUID b, long start, int limitTicks) {
            this(a, b, start, limitTicks, OUTSIDE_LIMIT);
        }

        public Duel(UUID a, UUID b, long start, int limitTicks, int outsideLimitTicks) {
            this.a = a;
            this.b = b;
            this.start = start;
            this.limit = limitTicks;
            this.outsideLimit = Math.max(1, outsideLimitTicks);
            this.countdown = new Countdown(start);
        }

        /** Ticks outside the ring before it counts as leaving it. */
        public int outsideLimit() {
            return outsideLimit;
        }

        public Phase phase(long now) {
            return countdown.running(now) ? Phase.COUNTDOWN : Phase.FIGHTING;
        }

        public int count(long now) {
            return countdown.count(now);
        }

        // 3, 2, 1 once each, then 0 for "Fight!"; -1 when there's nothing new to say
        public int announce(long now) {
            return countdown.announce(now);
        }

        public long fightStart() {
            return countdown.end();
        }

        public boolean has(UUID id) {
            return a.equals(id) || b.equals(id);
        }

        public UUID other(UUID id) {
            return a.equals(id) ? b : a;
        }

        public long outside(int side, long now) {
            return outsideSince[side] < 0 ? 0 : now - outsideSince[side];
        }

        public Outcome tick(long now, boolean aIn, boolean bIn, boolean aDown, boolean bDown, boolean aHere, boolean bHere) {
            if (!aHere || !bHere) {
                if (!aHere && !bHere) return new Outcome(null, null, Reason.LOGGED_OUT);
                return aHere ? new Outcome(a, b, Reason.LOGGED_OUT) : new Outcome(b, a, Reason.LOGGED_OUT);
            }
            if (phase(now) == Phase.COUNTDOWN) return null;
            if (aDown || bDown) {
                if (aDown && bDown) return new Outcome(null, null, Reason.KNOCKDOWN);
                return aDown ? new Outcome(b, a, Reason.KNOCKDOWN) : new Outcome(a, b, Reason.KNOCKDOWN);
            }
            track(0, aIn, now);
            track(1, bIn, now);
            boolean aOut = outside(0, now) >= outsideLimit, bOut = outside(1, now) >= outsideLimit;
            if (aOut && bOut) return new Outcome(null, null, Reason.LEFT_RING);
            if (aOut) return new Outcome(b, a, Reason.LEFT_RING);
            if (bOut) return new Outcome(a, b, Reason.LEFT_RING);
            if (now - fightStart() >= limit) return new Outcome(null, null, Reason.TIME);
            return null;
        }

        private void track(int side, boolean in, long now) {
            if (in) outsideSince[side] = -1;
            else if (outsideSince[side] < 0) outsideSince[side] = now;
        }
    }

    public static final class Challenges {
        private record Pair(UUID from, UUID to) {
        }

        // every open challenge and when it was sent. one per pair, so asking someone else in between can't ring the same bell twice
        private final Map<Pair, Long> open = new HashMap<>();
        // when a challenge was turned down, kept across logouts so relogging doesn't skip the wait
        private final Map<Pair, Long> declined = new HashMap<>();
        private final java.util.function.IntSupplier windowTicks;
        private final java.util.function.IntSupplier waitTicks;

        public Challenges() {
            this(() -> CHALLENGE_TICKS, () -> 0);
        }

        // read on every check, so a config change applies to challenges already sent
        public Challenges(java.util.function.IntSupplier windowTicks, java.util.function.IntSupplier waitTicks) {
            this.windowTicks = windowTicks;
            this.waitTicks = waitTicks;
        }

        public void challenge(UUID from, UUID to, long now) {
            open.values().removeIf(at -> now - at >= windowTicks.getAsInt());
            open.put(new Pair(from, to), now);
        }

        public boolean pending(UUID from, UUID to, long now) {
            Long at = open.get(new Pair(from, to));
            return at != null && now - at < windowTicks.getAsInt();
        }

        public boolean take(UUID from, UUID to, long now) {
            if (!pending(from, to, now)) return false;
            open.remove(new Pair(from, to));
            return true;
        }

        /** Takes back every challenge this player has open: their duel has begun, and an old one mustn't start another later. */
        public void withdraw(UUID from) {
            open.keySet().removeIf(p -> p.from.equals(from));
        }

        /** Turns a pending challenge down. The challenger then has to wait before asking that player again. */
        public boolean decline(UUID from, UUID to, long now) {
            if (!take(from, to, now)) return false;
            declined.values().removeIf(at -> now - at >= waitTicks.getAsInt());
            if (waitTicks.getAsInt() > 0) declined.put(new Pair(from, to), now);
            return true;
        }

        /** Ticks before {@code from} may challenge {@code to} again after being turned down, 0 when free to. */
        public long waitLeft(UUID from, UUID to, long now) {
            Long at = declined.get(new Pair(from, to));
            return at == null ? 0 : Math.max(0, waitTicks.getAsInt() - (now - at));
        }

        public int waits() {
            return declined.size();
        }

        public void forget(UUID player) {
            open.keySet().removeIf(p -> p.from.equals(player) || p.to.equals(player));
        }

        public void clear() {
            open.clear();
            declined.clear();
        }
    }

    /** Whether this player turns every duel challenge away. */
    public static boolean optedOut(CompoundTag persisted) {
        return persisted.getCompound(ROOT).getBoolean(OPTED_OUT);
    }

    public static void setOptedOut(CompoundTag persisted, boolean optedOut) {
        CompoundTag root = persisted.getCompound(ROOT);
        if (optedOut) root.putBoolean(OPTED_OUT, true);
        else root.remove(OPTED_OUT);
        persisted.put(ROOT, root);
    }

    public static void record(CompoundTag persisted, Result result) {
        CompoundTag root = persisted.getCompound(ROOT);
        CompoundTag duels = root.getCompound(DUELS);
        String key = switch (result) {
            case WIN -> "wins";
            case LOSS -> "losses";
            case DRAW -> "draws";
        };
        duels.putInt(key, duels.getInt(key) + 1);
        root.put(DUELS, duels);
        persisted.put(ROOT, root);
    }

    // wins, losses, draws
    public static int[] score(CompoundTag persisted) {
        CompoundTag duels = persisted.getCompound(ROOT).getCompound(DUELS);
        return new int[]{duels.getInt("wins"), duels.getInt("losses"), duels.getInt("draws")};
    }
}

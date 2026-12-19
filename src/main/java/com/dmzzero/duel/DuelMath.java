package com.dmzzero.duel;

import com.dmzzero.beam.BeamMath.V;
import net.minecraft.nbt.CompoundTag;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.IntSupplier;

public final class DuelMath {
    public static final int COUNTDOWN = Countdown.TICKS;
    public static final int OUTSIDE_LIMIT = 100;
    public static final int CHALLENGE_TICKS = 1200;
    public static final int SCORE_WINS = 0;
    public static final int SCORE_LOSSES = 1;
    public static final int SCORE_DRAWS = 2;
    public static final double EDGE_GAP = 1;
    private static final double MIN_LENGTH = 1e-6;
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

    public static boolean inRing(double dx, double dy, double dz, double radius) {
        boolean insideTheCircle = dx * dx + dz * dz <= radius * radius;
        boolean withinHeight = Math.abs(dy) <= radius;
        return insideTheCircle && withinHeight;
    }

    public static boolean bothFit(double dx, double dy, double dz, double radius) {
        return inRing(dx / 2, dy / 2, dz / 2, radius);
    }

    public static int fanOut(int i) {
        int step = (i + 1) / 2;
        return i % 2 == 0 ? -step : step;
    }

    public static double[][] exits(double dx, double dz, double radius, int count) {
        double reach = radius + EDGE_GAP;
        double facing = Math.hypot(dx, dz) < MIN_LENGTH ? 0 : Math.atan2(dz, dx);
        double[][] spots = new double[count][];
        for (int i = 0; i < count; i++) {
            double angle = facing + fanOut(i) * 2 * Math.PI / count;
            spots[i] = new double[]{Math.cos(angle) * reach, Math.sin(angle) * reach};
        }
        return spots;
    }

    public static final class Wall {
        public static final int GAP = 10;
        public static final int FRESH = 40;
        public static final int MOVES = 4;
        public static final int PER_TICK = 2;
        private final Map<UUID, Guard> guards = new HashMap<>();

        private static final class Guard {
            V outside;
            long seenAt;
            Long triedAt;
            int moves;
        }

        public void outside(UUID id, V at, long now) {
            Guard g = guards.computeIfAbsent(id, k -> new Guard());
            g.outside = at;
            g.seenAt = now;
            g.triedAt = null;
            g.moves = 0;
        }

        public void forget(UUID id) {
            guards.remove(id);
        }

        public boolean due(UUID id, long now) {
            Guard g = guards.get(id);
            return g == null || g.moves < MOVES && (g.triedAt == null || now - g.triedAt >= GAP);
        }

        public void tried(UUID id, long now, boolean moved) {
            Guard g = guards.computeIfAbsent(id, k -> new Guard());
            if (moved) g.moves++;
            g.triedAt = now;
        }

        public V back(UUID id, long now) {
            Guard g = guards.get(id);
            return g != null && g.outside != null && now - g.seenAt <= FRESH ? g.outside : null;
        }
    }

    public static final class Duel {
        private static final int SIDE_A = 0;
        private static final int SIDE_B = 1;
        private static final long INSIDE = -1;
        public final UUID a;
        public final UUID b;
        public final long start;
        private final int limit;
        private final int outsideLimit;
        private final long[] outsideSince = {INSIDE, INSIDE};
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

        public int outsideLimit() {
            return outsideLimit;
        }

        public Phase phase(long now) {
            return countdown.running(now) ? Phase.COUNTDOWN : Phase.FIGHTING;
        }

        public int count(long now) {
            return countdown.count(now);
        }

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
            if (!aHere || !bHere) return whoeverStayedWins(aHere, bHere);
            if (phase(now) == Phase.COUNTDOWN) return null;
            if (aDown || bDown) return whoeverStoodWins(aDown, bDown);
            track(SIDE_A, aIn, now);
            track(SIDE_B, bIn, now);
            boolean aOut = outside(SIDE_A, now) >= outsideLimit, bOut = outside(SIDE_B, now) >= outsideLimit;
            if (aOut && bOut) return new Outcome(null, null, Reason.LEFT_RING);
            if (aOut) return new Outcome(b, a, Reason.LEFT_RING);
            if (bOut) return new Outcome(a, b, Reason.LEFT_RING);
            if (now - fightStart() >= limit) return new Outcome(null, null, Reason.TIME);
            return null;
        }

        private Outcome whoeverStayedWins(boolean aHere, boolean bHere) {
            if (!aHere && !bHere) return new Outcome(null, null, Reason.LOGGED_OUT);
            return aHere ? new Outcome(a, b, Reason.LOGGED_OUT) : new Outcome(b, a, Reason.LOGGED_OUT);
        }

        private Outcome whoeverStoodWins(boolean aDown, boolean bDown) {
            if (aDown && bDown) return new Outcome(null, null, Reason.KNOCKDOWN);
            return aDown ? new Outcome(b, a, Reason.KNOCKDOWN) : new Outcome(a, b, Reason.KNOCKDOWN);
        }

        private void track(int side, boolean in, long now) {
            if (in) outsideSince[side] = INSIDE;
            else if (outsideSince[side] < 0) outsideSince[side] = now;
        }
    }

    public static final class Challenges {
        private record Pair(UUID from, UUID to) {
        }

        private final Map<Pair, Long> open = new HashMap<>();
        private final Map<Pair, Long> declined = new HashMap<>();
        private final IntSupplier windowTicks;
        private final IntSupplier waitTicks;

        public Challenges() {
            this(() -> CHALLENGE_TICKS, () -> 0);
        }

        public Challenges(IntSupplier windowTicks, IntSupplier waitTicks) {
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

        public UUID latest(UUID to, long now) {
            UUID from = null;
            long newest = Long.MIN_VALUE;
            for (Map.Entry<Pair, Long> e : open.entrySet()) {
                if (!e.getKey().to.equals(to) || now - e.getValue() >= windowTicks.getAsInt() || e.getValue() < newest) continue;
                newest = e.getValue();
                from = e.getKey().from;
            }
            return from;
        }

        public void withdraw(UUID from) {
            open.keySet().removeIf(p -> p.from.equals(from));
        }

        public boolean decline(UUID from, UUID to, long now) {
            if (!take(from, to, now)) return false;
            declined.values().removeIf(at -> now - at >= waitTicks.getAsInt());
            if (waitTicks.getAsInt() > 0) declined.put(new Pair(from, to), now);
            return true;
        }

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

    public static int[] score(CompoundTag persisted) {
        CompoundTag duels = persisted.getCompound(ROOT).getCompound(DUELS);
        int[] score = new int[3];
        score[SCORE_WINS] = duels.getInt("wins");
        score[SCORE_LOSSES] = duels.getInt("losses");
        score[SCORE_DRAWS] = duels.getInt("draws");
        return score;
    }
}

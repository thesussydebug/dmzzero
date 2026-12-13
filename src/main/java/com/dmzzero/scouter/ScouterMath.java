package com.dmzzero.scouter;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class ScouterMath {
    public static final int SPIKE_WINDOW = 60;
    public static final int SAMPLE_EVERY = 20;
    public static final int HEAR_AGAIN = 600;
    public static final int PING_COOLDOWN = 40;
    public static final double SIDE_DEADBAND = 0.15;
    private static final int FORGET_AFTER = 200;
    private static final String[] POINTS = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};

    private ScouterMath() {
    }

    public enum Channel {
        RED(0xFF5555), BLUE(0x55AAFF), GREEN(0x55FF55), PURPLE(0xC77DFF);

        public final int color;

        Channel(int color) {
            this.color = color;
        }

        public static Channel of(String itemPath) {
            if (itemPath == null) return null;
            for (Channel c : values()) {
                if (itemPath.equals(c.name().toLowerCase(Locale.ROOT) + "_scouter")) return c;
            }
            return null;
        }

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public record Spike(double from, double to) {
    }

    private record Sample(long at, double bp) {
    }

    public static final class SpikeWatch {
        private final Map<UUID, Deque<Sample>> history = new HashMap<>();

        public Spike sample(UUID target, long now, double bp, double ratio, double min) {
            Deque<Sample> h = history.computeIfAbsent(target, k -> new ArrayDeque<>());
            while (!h.isEmpty() && h.peekFirst().at < now - SPIKE_WINDOW) h.pollFirst();
            Spike spike = null;
            if (!h.isEmpty() && bp >= min) {
                double base = Double.MAX_VALUE;
                for (Sample s : h) base = Math.min(base, s.bp);
                if (bp >= base * ratio && bp > base) spike = new Spike(base, bp);
            }
            if (spike != null) h.clear();
            h.addLast(new Sample(now, bp));
            return spike;
        }

        public void forget(UUID target) {
            history.remove(target);
        }

        public void prune(long now) {
            history.values().removeIf(h -> h.isEmpty() || h.peekLast().at < now - FORGET_AFTER);
        }

        public int size() {
            return history.size();
        }

        public void clear() {
            history.clear();
        }
    }

    public static final class Heard {
        private record Key(UUID wearer, UUID target) {
        }

        private final Map<Key, Long> last = new HashMap<>();

        public boolean tryHear(UUID wearer, UUID target, long now) {
            Key key = new Key(wearer, target);
            Long at = last.get(key);
            if (at != null && now - at < HEAR_AGAIN) return false;
            last.put(key, now);
            return true;
        }

        public boolean heardEarlier(UUID wearer, UUID target, long now) {
            Long at = last.get(new Key(wearer, target));
            return at != null && now - at >= SAMPLE_EVERY && now - at < HEAR_AGAIN;
        }

        public void prune(long now) {
            for (Iterator<Long> it = last.values().iterator(); it.hasNext(); ) {
                if (now - it.next() >= HEAR_AGAIN) it.remove();
            }
        }

        public void forget(UUID player) {
            last.keySet().removeIf(k -> Objects.equals(k.wearer, player) || Objects.equals(k.target, player));
        }

        public void clear() {
            last.clear();
        }
    }

    public static final class PingCooldowns {
        private final Map<UUID, Long> last = new HashMap<>();

        public boolean tryPing(UUID sender, long now) {
            Long at = last.get(sender);
            if (at != null && now - at < PING_COOLDOWN) return false;
            last.put(sender, now);
            return true;
        }

        public long remaining(UUID sender, long now) {
            Long at = last.get(sender);
            return at == null ? 0 : Math.max(0, PING_COOLDOWN - (now - at));
        }

        public void forget(UUID sender) {
            last.remove(sender);
        }

        public void clear() {
            last.clear();
        }
    }

    public static String compass(double dx, double dz) {
        double angle = Math.toDegrees(Math.atan2(dx, -dz));
        int index = Math.floorMod((int) Math.round(angle / 45.0), 8);
        return POINTS[index];
    }

    public static boolean finite(double x, double y, double z) {
        return Double.isFinite(x) && Double.isFinite(y) && Double.isFinite(z);
    }

    public static String reading(double bp) {
        return String.format(Locale.US, "%,d", Math.max(0L, Math.round(bp)));
    }

    public static String charge(String technique, float percent) {
        return technique + " " + Math.max(0, Math.round(percent)) + "%";
    }

    public static String clash(String first, float firstShare, String second, boolean firstOnRight) {
        int ahead = Math.max(0, Math.min(100, Math.round(firstShare * 100f)));
        String a = first + " " + ahead + "%", b = second + " " + (100 - ahead) + "%";
        return firstOnRight ? b + " · " + a : a + " · " + b;
    }

    public static boolean firstOnRight(double across, double length, boolean wasOnRight) {
        if (!(length > 0) || !Double.isFinite(across)) return wasOnRight;
        double side = across / length;
        if (side > SIDE_DEADBAND) return false;
        if (side < -SIDE_DEADBAND) return true;
        return wasOnRight;
    }
}

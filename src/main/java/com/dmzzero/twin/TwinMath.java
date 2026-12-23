package com.dmzzero.twin;

import java.util.List;

public final class TwinMath {
    public static final float FULL = 100f;
    public static final float LEAST = 10f;
    public static final float OVERCHARGED = 175f;
    public static final float MOST = 400f;
    static final float CATCH_UP = 10f;
    static final float MOST_TIMES_BIGGER = 2f;
    static final float KI_LEFT = 2f;
    static final float AHEAD = 25f;
    static final double REGEN_SECONDS_LOST = 1;
    static final double TICKS_PER_SECOND = 20;
    static final float GLIDE = 0.2f;
    static final float CLOSE_ENOUGH = 0.3f;

    private TwinMath() {
    }

    public static float next(float percent, float firstBefore, float firstNow) {
        return Math.min(firstNow, percent + Math.max(0f, firstNow - firstBefore) + CATCH_UP);
    }

    public static float glide(float shown, float percent) {
        float next = shown + (percent - shown) * GLIDE;
        return Math.abs(next - percent) <= CLOSE_ENOUGH ? percent : next;
    }

    public static float fill(float percent, float from, float to) {
        return Math.max(0f, Math.min(1f, (percent - from) / (to - from)));
    }

    public static float share(float percent, float firstPercent) {
        return firstPercent > 0 ? Math.max(0f, Math.min(1f, percent / firstPercent)) : 0f;
    }

    public static float cost(double full, float paid, float due) {
        return (float) Math.max(0, full * (due - paid));
    }

    public static double added(double costliest, double price, double share) {
        return Math.max(0, price - costliest) + Math.min(price, costliest) * share;
    }

    public static float push(float burst, double bonus, float share) {
        return (float) (burst * (1 + bonus * Math.max(0f, Math.min(1f, share))));
    }

    public static float reach(float firstPercent, float most) {
        return Math.max(firstPercent, Math.min(most, Math.max(OVERCHARGED, firstPercent + AHEAD)));
    }

    public static float goal(float firstPercent, float most) {
        return firstPercent < FULL ? FULL : reach(firstPercent, most);
    }

    public static double firstNeeds(double price, float charged, float reached) {
        return price * Math.max(0, reached - charged) / 2;
    }

    public static double regained(double perSecond, float step, float left) {
        return step > 0 ? perSecond * Math.max(0, left / step / TICKS_PER_SECOND - REGEN_SECONDS_LOST) : 0;
    }

    public static double spare(float ki, double needed, double regained) {
        return ki - KI_LEFT - Math.max(0, needed - regained);
    }

    public static float paced(float percent, float next, double paidShare, float goal, float step, float left) {
        if (paidShare >= 1) return next;
        float way = step > 0 ? step / (step + left) : 1f;
        return Math.min(next, percent + (float) ((goal - percent) * Math.max(0, paidShare) * way));
    }

    public static int cooldown(int firstTicks, int firstFull, int secondFull, float share) {
        return (int) Math.ceil((double) firstTicks * secondFull / Math.max(1, firstFull) * share);
    }

    public static boolean counts(float percent) {
        return percent >= LEAST;
    }

    public record Part(double power, double share) {
        private boolean adds() {
            return power > 0 && share > 0;
        }
    }

    public static double power(double first, List<Part> joined, double scale) {
        List<Part> adding = joined.stream().filter(Part::adds).toList();
        double strongest = first;
        for (Part part : adding) strongest = Math.max(strongest, first + Math.min(1, part.share) * (part.power - first));
        double sum = raised(first, strongest, scale);
        for (Part part : adding) sum += raised(part.power, strongest, scale) * part.share;
        return sum;
    }

    private static double raised(double power, double strongest, double scale) {
        return power + Math.max(0, strongest - power) * scale;
    }

    public static double damage(double shot, double firstPower, double power) {
        if (!(shot > 0) || !(firstPower > 0) || !(power > firstPower)) return 0;
        return shot * (power - firstPower) / firstPower;
    }

    public static float xp(int xp, float share, int learners) {
        return xp * Math.max(0f, Math.min(1f, share)) / Math.max(1, learners);
    }

    public static float growth(float percent, float firstSize, float secondSize, double share) {
        if (!(firstSize > 0) || !(secondSize > 0) || !(share > 0) || !(percent > 0)) return 0f;
        return (float) (share * Math.min(FULL, percent) / FULL * Math.min(MOST_TIMES_BIGGER, secondSize / firstSize));
    }

    public static int layers(int first, int second) {
        return Math.max(first, second) + 1;
    }

    public static boolean fits(int first, int second, int limit) {
        return layers(first, second) <= limit;
    }
}

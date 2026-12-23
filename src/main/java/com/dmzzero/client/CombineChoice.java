package com.dmzzero.client;

import com.dmzzero.twin.TwinRules;
import com.dragonminez.common.stats.techniques.KiAttackData;
import net.minecraft.SharedConstants;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

public final class CombineChoice {
    private boolean combined;
    private String first = "";
    private String second = "";
    private String name = "";

    public interface Holder {
        CombineChoice dmzzero$choice();
    }

    public boolean combined() {
        return combined && first() != null && second() != null;
    }

    public boolean open() {
        List<String> firsts = CombinePicks.firsts();
        if (firsts.isEmpty()) return false;
        if (!firsts.contains(first)) first = firsts.get(0);
        keepSecond();
        combined = true;
        return true;
    }

    public void close() {
        combined = false;
    }

    public KiAttackData first() {
        return CombinePicks.known(first);
    }

    public KiAttackData second() {
        return CombinePicks.known(second);
    }

    public KiAttackData addedTo(KiAttackData made) {
        return !combined && !second.isEmpty() && TwinRules.carries(made) && CombinePicks.seconds("").contains(second) ? second() : null;
    }

    public double shownKi(KiAttackData made, double own) {
        KiAttackData added = addedTo(made);
        return added == null ? own : CombinedStats.of(made).with(added).kiOver(own);
    }

    public int shownSeconds(KiAttackData made, int own) {
        KiAttackData added = addedTo(made);
        return added == null ? own : Math.max(own, Mth.positiveCeilDiv(CombinedStats.of(added).cooldown(), SharedConstants.TICKS_PER_SECOND));
    }

    public double shownPrice(KiAttackData made, double own) {
        KiAttackData added = addedTo(made);
        return added == null ? own : own + TwinRules.price(added);
    }

    public String shownDamage(KiAttackData made, String own) {
        KiAttackData added = addedTo(made);
        return added == null ? own : own + " (" + CombinedStats.of(made).with(added).percent() + "%)";
    }

    public void nextFirst(int direction) {
        first = next(CombinePicks.firsts(), first, direction);
        keepSecond();
        name = "";
    }

    public void nextSecond(int direction) {
        second = next(CombinePicks.seconds(first), second, direction);
        name = "";
    }

    public void nextAdded(int direction) {
        List<String> choices = new ArrayList<>(List.of(""));
        choices.addAll(CombinePicks.seconds(""));
        second = next(choices, second, direction);
    }

    private void keepSecond() {
        List<String> seconds = CombinePicks.seconds(first);
        if (!seconds.contains(second)) second = seconds.isEmpty() ? "" : seconds.get(0);
    }

    private static String next(List<String> choices, String now, int direction) {
        if (choices.isEmpty()) return now;
        int at = choices.indexOf(now);
        return choices.get(at < 0 ? 0 : Math.floorMod(at + direction, choices.size()));
    }

    public KiAttackData look(int inside, int edge, int outline) {
        KiAttackData look = TwinRules.copy(first());
        look.setColorInterior(inside);
        look.setColorExterior(edge);
        look.setColorOutline(outline);
        return look;
    }

    public int price() {
        return TwinRules.price(first()) + TwinRules.price(second());
    }

    public float ki() {
        return stats().ki();
    }

    public int castTicks() {
        return first().getActualCastTime();
    }

    public int cooldownTicks() {
        return stats().cooldown();
    }

    public int damagePercent() {
        return stats().percent();
    }

    private CombinedStats stats() {
        return CombinedStats.of(first()).with(second());
    }

    String name() {
        return name.isBlank() ? CombinePicks.pairName(first(), second()) : name.trim();
    }

    void rename(String name) {
        this.name = name;
    }
}

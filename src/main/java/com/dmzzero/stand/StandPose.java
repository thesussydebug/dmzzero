package com.dmzzero.stand;

import net.minecraft.core.Rotations;
import net.minecraft.network.chat.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** The poses a crouch-click puts an armor stand through, in order. In degrees: head, body, left arm, right arm, left leg, right leg. */
public enum StandPose {
    FIGHTING_STANCE("Fighting stance", Group.FIGHTER, r(0, 0, 0), r(0, 0, 0),
            r(-85, 15, 0), r(-45, -25, 0), r(-25, 0, -4), r(22, 0, 8)),
    ARMS_CROSSED("Arms crossed", Group.FIGHTER, r(0, 0, 0), r(0, 0, 0),
            r(-62, 42, 0), r(-50, -48, 0), r(0, 0, -4), r(0, 0, 4)),
    KAMEHAMEHA_CHARGE("Kamehameha, charging", Group.FIGHTER, r(0, 0, 0), r(0, 15, 0),
            r(-52, 68, 0), r(10, -20, 0), r(-22, 0, -6), r(22, 0, 8)),
    KAMEHAMEHA("Kamehameha", Group.FIGHTER, r(0, 0, 0), r(0, 0, 0),
            r(-90, 19, 0), r(-90, -19, 0), r(-28, 0, -5), r(26, 0, 6)),
    SPECIAL_BEAM_CANNON("Special Beam Cannon", Group.FIGHTER, r(0, 0, 0), r(0, 0, 0),
            r(-45, 60, 0), r(-142, -32, 0), r(0, 0, -6), r(0, 0, 6)),
    MASENKO("Masenko", Group.FIGHTER, r(0, 0, 0), r(0, 0, 0),
            r(-150, 28, 0), r(-150, -28, 0), r(-15, 0, -6), r(15, 0, 8)),
    SPIRIT_BOMB("Spirit Bomb", Group.FIGHTER, r(-28, 0, 0), r(0, 0, 0),
            r(-172, 0, 18), r(-172, 0, -18), r(0, 0, -6), r(0, 0, 6)),
    POWER_UP("Powering up", Group.FIGHTER, r(-10, 0, 0), r(0, 0, 0),
            r(-25, 0, -38), r(-25, 0, 38), r(0, 0, -18), r(0, 0, 18)),
    FUSION_LEFT("Fusion Dance, left", Group.FUSION, r(0, 0, 12), r(0, 0, 6),
            r(0, 0, -100), r(0, 0, 172), r(0, 0, 4), r(0, 0, 38)),
    FUSION_RIGHT("Fusion Dance, right", Group.FUSION, r(0, 0, -12), r(0, 0, -6),
            r(0, 0, -172), r(0, 0, 100), r(0, 0, -38), r(0, 0, -4)),
    GINYU("Captain Ginyu", Group.GINYU_FORCE, r(0, 0, 0), r(0, 0, 0),
            r(0, 0, -140), r(0, 0, 140), r(0, 0, -28), r(0, 0, 28)),
    RECOOME("Recoome", Group.GINYU_FORCE, r(0, -35, 0), r(0, 0, 0),
            r(0, 0, -150), r(0, 0, 55), r(0, 0, -42), r(0, 0, 8)),
    JEICE("Jeice", Group.GINYU_FORCE, r(0, 35, 0), r(0, 0, 0),
            r(0, 0, -55), r(0, 0, 150), r(0, 0, -8), r(0, 0, 42)),
    BURTER("Burter", Group.GINYU_FORCE, r(0, -45, 0), r(0, 0, -6),
            r(-90, -90, 0), r(-90, -62, 0), r(0, 0, 4), r(0, 0, 48)),
    GULDO("Guldo", Group.GINYU_FORCE, r(6, 0, 0), r(0, 0, 0),
            r(0, 0, -95), r(0, 0, 95), r(-70, -25, 0), r(0, 0, 6));

    public enum Group {FIGHTER, FUSION, GINYU_FORCE}

    private final String english;
    private final Group group;
    private final StandAngles angles;

    StandPose(String english, Group group, Rotations head, Rotations body, Rotations leftArm, Rotations rightArm, Rotations leftLeg, Rotations rightLeg) {
        this.english = english;
        this.group = group;
        this.angles = new StandAngles(head, body, leftArm, rightArm, leftLeg, rightLeg);
    }

    public StandAngles angles() {
        return angles;
    }

    public String key() {
        return "pose.dmzzero." + name().toLowerCase(Locale.ROOT);
    }

    public String english() {
        return english;
    }

    public Component title() {
        return Component.translatableWithFallback(key(), english);
    }

    /** The pose a stand at these angles is in, or null when it's none of these. */
    public static StandPose matching(StandAngles angles) {
        for (StandPose pose : values()) if (pose.angles.equals(angles)) return pose;
        return null;
    }

    /** The poses a server has turned on, in the order clicking goes through them. */
    public static List<StandPose> cycle(boolean fusion, boolean ginyuForce) {
        return Arrays.stream(values())
                .filter(p -> p.group == Group.FIGHTER || (p.group == Group.FUSION ? fusion : ginyuForce))
                .toList();
    }

    /** The place after {@code at}, or with {@code back} the one before, of {@code count}. -1, between last and first, is how the stand stood before. */
    public static int step(int at, int count, boolean back) {
        if (back) return at < 0 ? count - 1 : at - 1;
        return at + 1 < count ? at + 1 : -1;
    }

    private static Rotations r(float x, float y, float z) {
        return new Rotations(x, y, z);
    }
}

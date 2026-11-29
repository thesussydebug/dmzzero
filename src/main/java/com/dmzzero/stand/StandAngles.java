package com.dmzzero.stand;

import net.minecraft.core.Rotations;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.decoration.ArmorStand;

/** The angles of an armor stand's six parts, saved under the names vanilla saves them by. */
public record StandAngles(Rotations head, Rotations body, Rotations leftArm, Rotations rightArm, Rotations leftLeg, Rotations rightLeg) {
    /** How vanilla places a stand. Its own constants are private. */
    public static final StandAngles VANILLA = new StandAngles(new Rotations(0, 0, 0), new Rotations(0, 0, 0),
            new Rotations(-10, 0, -10), new Rotations(-15, 0, 10), new Rotations(-1, 0, -1), new Rotations(1, 0, 1));

    public static StandAngles of(ArmorStand stand) {
        return new StandAngles(stand.getHeadPose(), stand.getBodyPose(), stand.getLeftArmPose(), stand.getRightArmPose(),
                stand.getLeftLegPose(), stand.getRightLegPose());
    }

    public void applyTo(ArmorStand stand) {
        stand.setHeadPose(head);
        stand.setBodyPose(body);
        stand.setLeftArmPose(leftArm);
        stand.setRightArmPose(rightArm);
        stand.setLeftLegPose(leftLeg);
        stand.setRightLegPose(rightLeg);
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.put("Head", head.save());
        tag.put("Body", body.save());
        tag.put("LeftArm", leftArm.save());
        tag.put("RightArm", rightArm.save());
        tag.put("LeftLeg", leftLeg.save());
        tag.put("RightLeg", rightLeg.save());
        return tag;
    }

    /** What {@link #save} wrote. A part that's missing stands the way vanilla places it. */
    public static StandAngles load(CompoundTag tag) {
        return new StandAngles(part(tag, "Head", VANILLA.head), part(tag, "Body", VANILLA.body),
                part(tag, "LeftArm", VANILLA.leftArm), part(tag, "RightArm", VANILLA.rightArm),
                part(tag, "LeftLeg", VANILLA.leftLeg), part(tag, "RightLeg", VANILLA.rightLeg));
    }

    private static Rotations part(CompoundTag tag, String name, Rotations missing) {
        return tag.contains(name, Tag.TAG_LIST) ? new Rotations(tag.getList(name, Tag.TAG_FLOAT)) : missing;
    }
}

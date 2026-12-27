package com.dmzzero.dragon;

import java.util.List;

public enum DragonFace {
    SHENRON("shenron", 0f, 7f, -203.95f, 7f,
            new Patch(0, 3, 24, 25), new Patch(0, 4, 23, 24), new Patch(1, 4, 22, 23)),
    PORUNGA("porunga", 6.9f, 11f, -8.71f, 12f,
            new Patch(0, 8, 197.54f, 199.54f), new Patch(0, 9, 195.54f, 197.54f)),
    PORUNGA_DAIMA("porunga_daima", 6.9f, 11f, -6.77f, 12f,
            new Patch(0, 8, 217.14f, 219.14f), new Patch(0, 9, 215.14f, 217.14f));

    public record Patch(float outer, float inner, float bottom, float top) {
    }

    private final String id;
    private final float middle;
    private final float halfWidth;
    private final float front;
    private final float glow;
    private final List<Patch> eye;

    DragonFace(String id, float middle, float halfWidth, float front, float glow, Patch... eye) {
        this.id = id;
        this.middle = middle;
        this.halfWidth = halfWidth;
        this.front = front;
        this.glow = glow;
        this.eye = List.of(eye);
    }

    public static DragonFace of(String dragon) {
        for (DragonFace face : values()) {
            if (face.id.equals(dragon)) return face;
        }
        return null;
    }

    public float across(int side, float fromEdge) {
        return middle + side * (halfWidth - fromEdge);
    }

    public float front() {
        return front;
    }

    public float glow() {
        return glow;
    }

    public List<Patch> eye() {
        return eye;
    }

    public float eyeMiddle() {
        return (float) eye.stream().mapToDouble(p -> (p.outer + p.inner) / 2).average().orElse(0);
    }

    public float eyeHeight() {
        return (float) eye.stream().mapToDouble(p -> (p.bottom + p.top) / 2).average().orElse(0);
    }
}

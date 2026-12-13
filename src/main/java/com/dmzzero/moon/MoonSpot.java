package com.dmzzero.moon;

import com.dmzzero.beam.BeamMath.V;

public record MoonSpot(V direction, double radius) {

    public static MoonSpot at(double x, double y, double z, double radius) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z) || !Double.isFinite(radius)) return null;
        return new MoonSpot(new V(x, y, z), Math.max(0, radius));
    }
}

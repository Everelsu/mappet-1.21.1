package mchorse.mappet.api.scripts.code;

import mchorse.mappet.utils.MathUtils;
import mchorse.mappet.utils.interps.Lerps;

/**
 * Math helper exposed as `mappet.math` in JS scripts (backed by ported BBS MathUtils & Lerps).
 */
public class ScriptMath {
    public double clamp(double value, double min, double max) {
        return MathUtils.clamp(value, min, max);
    }

    public double lerp(double a, double b, double t) {
        return Lerps.lerp(a, b, t);
    }

    public double random() {
        return Math.random();
    }

    public double random(double max) {
        return Math.random() * max;
    }

    public double random(double min, double max) {
        return min + Math.random() * (max - min);
    }

    public int randomInt(int min, int max) {
        return min + (int) Math.floor(Math.random() * (max - min + 1));
    }

    public double distance(double x1, double y1, double z1, double x2, double y2, double z2) {
        double dx = x2 - x1;
        double dy = y2 - y1;
        double dz = z2 - z1;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public double toDegrees(double radians) {
        return Math.toDegrees(radians);
    }

    public double toRadians(double degrees) {
        return Math.toRadians(degrees);
    }
}

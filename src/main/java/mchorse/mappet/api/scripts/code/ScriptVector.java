package mchorse.mappet.api.scripts.code;

import net.minecraft.world.phys.Vec3;

/**
 * 3D vector helper exposed to Mappet scripts.
 */
public class ScriptVector {
    public double x;
    public double y;
    public double z;

    public ScriptVector(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public ScriptVector(Vec3 vec) {
        this(vec.x, vec.y, vec.z);
    }

    public ScriptVector add(double x, double y, double z) {
        return new ScriptVector(this.x + x, this.y + y, this.z + z);
    }

    public ScriptVector add(ScriptVector other) {
        return this.add(other.x, other.y, other.z);
    }

    public ScriptVector sub(ScriptVector other) {
        return new ScriptVector(this.x - other.x, this.y - other.y, this.z - other.z);
    }

    public ScriptVector mul(double scalar) {
        return new ScriptVector(this.x * scalar, this.y * scalar, this.z * scalar);
    }

    public double length() {
        return Math.sqrt(this.x * this.x + this.y * this.y + this.z * this.z);
    }

    public ScriptVector normalize() {
        double len = this.length();
        return len < 1e-6 ? new ScriptVector(0, 0, 0) : new ScriptVector(this.x / len, this.y / len, this.z / len);
    }

    public double distanceTo(ScriptVector other) {
        return this.sub(other).length();
    }

    public Vec3 toVec3() {
        return new Vec3(this.x, this.y, this.z);
    }

    @Override
    public String toString() {
        return "ScriptVector(" + this.x + ", " + this.y + ", " + this.z + ")";
    }
}

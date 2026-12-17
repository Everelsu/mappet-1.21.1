package mchorse.mappet.api.regions;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public record RegionShape(String type, Vec3 offset, Vec3 radius) {
    public static final String BOX = "box";
    public static final String SPHERE = "sphere";
    public static final String CYLINDER = "cylinder";

    public static RegionShape read(CompoundTag tag) {
        String type = tag.getString("Type");
        Vec3 offset = new Vec3(number(tag, "PosX", 0), number(tag, "PosY", 0), number(tag, "PosZ", 0));
        if (type.equals(BOX)) {
            return new RegionShape(type, offset, new Vec3(radius(tag, "SizeX"), radius(tag, "SizeY"), radius(tag, "SizeZ")));
        }
        if (type.equals(SPHERE) || type.equals(CYLINDER)) {
            double horizontal = radius(tag, "Horizontal");
            return new RegionShape(type, offset, new Vec3(horizontal, radius(tag, "Vertical"), horizontal));
        }
        return null;
    }

    public AABB bounds(Vec3 origin) {
        Vec3 center = origin.add(this.offset);
        return new AABB(center.subtract(this.radius), center.add(this.radius));
    }

    public boolean contains(Vec3 origin, Vec3 point) {
        Vec3 relative = point.subtract(origin).subtract(this.offset);
        if (this.type.equals(BOX)) {
            return Math.abs(relative.x) < this.radius.x && Math.abs(relative.y) < this.radius.y
                    && Math.abs(relative.z) < this.radius.z;
        }
        if (this.radius.x <= 0 || this.radius.y <= 0) return false;
        double x = relative.x / this.radius.x;
        double y = relative.y / this.radius.y;
        double z = relative.z / this.radius.z;
        return this.type.equals(SPHERE) ? x * x + y * y + z * z <= 1 : Math.abs(y) < 1 && x * x + z * z <= 1;
    }

    public static double number(CompoundTag tag, String key, double fallback) {
        if (!tag.contains(key, Tag.TAG_ANY_NUMERIC)) return fallback;
        double value = tag.getDouble(key);
        return Double.isFinite(value) ? Math.clamp(value, -30_000_000, 30_000_000) : fallback;
    }

    private static double radius(CompoundTag tag, String key) {
        return Math.max(0, number(tag, key, 1));
    }
}

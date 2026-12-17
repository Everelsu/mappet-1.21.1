package mchorse.mappet.api.huds;

import mchorse.mappet.api.utils.AbstractData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

public final class HudScene extends AbstractData {
    public final List<Layer> layers = new ArrayList<>();
    public float fov = 70;
    public boolean hide;
    public boolean global;
    private CompoundTag original = new CompoundTag();

    @Override public CompoundTag serializeNBT() {
        CompoundTag tag = this.original.copy();
        tag.putFloat("Fov", this.fov);
        tag.putBoolean("Hide", this.hide);
        tag.putBoolean("Global", this.global);
        ListTag layers = new ListTag();
        for (Layer layer : this.layers) layers.add(layer.write());
        tag.put("Morphs", layers);
        return tag;
    }

    @Override public void deserializeNBT(CompoundTag tag) {
        this.original = tag.copy();
        this.fov = finite(tag, "Fov", 70, 5, 170);
        this.hide = tag.getBoolean("Hide");
        this.global = tag.getBoolean("Global");
        this.layers.clear();
        ListTag layers = tag.getList("Morphs", Tag.TAG_COMPOUND);
        for (int i = 0; i < layers.size(); i++) this.layers.add(new Layer(layers.getCompound(i)));
    }

    private static float finite(CompoundTag tag, String key, float fallback, float low, float high) {
        if (!tag.contains(key, Tag.TAG_ANY_NUMERIC)) return fallback;
        float value = tag.getFloat(key);
        return Float.isFinite(value) ? Math.clamp(value, low, high) : fallback;
    }

    public static final class Layer {
        public String text = "";
        public int color = 0xFFFFFF;
        public boolean ortho = true;
        public float anchorX = 0.5F;
        public float anchorY = 0.5F;
        public int expire;
        public CompoundTag morph = new CompoundTag();
        public final float[] translate = {0, 0, 0};
        public final float[] scale = {1, 1, 1};
        public final float[] rotate = {0, 0, 0};
        private final CompoundTag original;

        public Layer() { this.original = new CompoundTag(); }

        public Layer(CompoundTag tag) {
            this.original = tag.copy();
            this.text = tag.getString("Text");
            this.color = tag.contains("Color", Tag.TAG_ANY_NUMERIC) ? tag.getInt("Color") : 0xFFFFFF;
            this.ortho = tag.getBoolean("Ortho");
            this.anchorX = finite(tag, "OrthoX", 0, 0, 1);
            this.anchorY = finite(tag, "OrthoY", 0, 0, 1);
            this.expire = Math.max(0, tag.getInt("Expire"));
            this.morph = tag.getCompound("Morph").copy();
            readVector(tag, "Translate", this.translate);
            readVector(tag, "Scale", this.scale);
            readVector(tag, "Rotate", this.rotate);
        }

        public CompoundTag write() {
            CompoundTag tag = this.original.copy();
            tag.putString("Text", this.text);
            tag.putInt("Color", this.color);
            tag.putBoolean("Ortho", this.ortho);
            tag.putFloat("OrthoX", this.anchorX);
            tag.putFloat("OrthoY", this.anchorY);
            tag.putInt("Expire", this.expire);
            if (this.morph.isEmpty()) tag.remove("Morph");
            else tag.put("Morph", this.morph.copy());
            writeVector(tag, "Translate", this.translate);
            writeVector(tag, "Scale", this.scale);
            writeVector(tag, "Rotate", this.rotate);
            return tag;
        }

        public String entityId() {
            return this.morph.getString("Type").equals("ENTITY") ? this.morph.getString("EntityId") : "";
        }

        private static void readVector(CompoundTag tag, String key, float[] values) {
            ListTag list = tag.getList(key, Tag.TAG_FLOAT);
            for (int i = 0; i < Math.min(3, list.size()); i++) {
                float value = list.getFloat(i);
                if (Float.isFinite(value)) values[i] = Math.clamp(value, -10000, 10000);
            }
        }

        private static void writeVector(CompoundTag tag, String key, float[] values) {
            ListTag list = new ListTag();
            for (float value : values) list.add(FloatTag.valueOf(value));
            tag.put(key, list);
        }
    }
}

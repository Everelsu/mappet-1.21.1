package mchorse.mappet.api.morphs;

import mchorse.mappet.utils.EnumUtils;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.nbt.CompoundTag;

/**
 * Modular Morph descriptor replacing Metamorph for 1.21.1.
 * Supports vanilla entities, skinnable humanoid NPCs, and optional GeckoLib animated models.
 */
public class MorphData implements ICompoundSerializable {
    public MorphType type = MorphType.PLAYER;
    public String entityId = "minecraft:villager";
    public String skin = "";
    public String geoModel = "";
    public String geoTexture = "";
    public String geoAnimation = "";
    public float scale = 1.0F;
    public CompoundTag entityNbt = new CompoundTag();

    public MorphData copy() {
        MorphData copy = new MorphData();
        copy.deserializeNBT(this.serializeNBT());
        return copy;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Type", this.type.name());
        if (!this.entityId.isEmpty()) tag.putString("EntityId", this.entityId);
        if (!this.skin.isEmpty()) tag.putString("Skin", this.skin);
        if (!this.geoModel.isEmpty()) tag.putString("GeoModel", this.geoModel);
        if (!this.geoTexture.isEmpty()) tag.putString("GeoTexture", this.geoTexture);
        if (!this.geoAnimation.isEmpty()) tag.putString("GeoAnimation", this.geoAnimation);
        if (Math.abs(this.scale - 1.0F) > 1e-4F) tag.putFloat("Scale", this.scale);
        if (!this.entityNbt.isEmpty()) tag.put("EntityNbt", this.entityNbt.copy());
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.type = EnumUtils.getValue(tag.getString("Type"), MorphType.values(), MorphType.PLAYER);
        this.entityId = tag.contains("EntityId") ? tag.getString("EntityId") : "minecraft:villager";
        this.skin = tag.getString("Skin");
        this.geoModel = tag.getString("GeoModel");
        this.geoTexture = tag.getString("GeoTexture");
        this.geoAnimation = tag.getString("GeoAnimation");
        this.scale = tag.contains("Scale") ? tag.getFloat("Scale") : 1.0F;
        this.entityNbt = tag.contains("EntityNbt") ? tag.getCompound("EntityNbt").copy() : new CompoundTag();
    }

    public enum MorphType {
        PLAYER,
        ENTITY,
        GECKOLIB
    }
}

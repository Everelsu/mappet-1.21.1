package mchorse.mappet.api.morphs;

import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

public final class ConditionModelVariant {
    private final CompoundTag source;
    private final Checker checker = new Checker();
    private final boolean supported;
    public final MorphData morph = new MorphData();

    public ConditionModelVariant(CompoundTag source) {
        this.source = source.copy();
        this.supported = this.checker.read(source.get("checker"));
        CompoundTag model = source.getCompound("morph");
        this.morph.deserializeNBT(model);
        ResourceLocation legacy = ResourceLocation.tryParse(model.getString("Name"));
        if (!model.contains("Type") && legacy != null && !legacy.getPath().isBlank()
                && !legacy.getPath().contains(".")) {
            this.morph.type = MorphData.MorphType.ENTITY;
            this.morph.entityId = legacy.toString();
            if (model.contains("EntityData", Tag.TAG_COMPOUND)) this.morph.entityNbt = model.getCompound("EntityData").copy();
        }
    }

    public CompoundTag write() { return this.source.copy(); }

    public static int select(List<ConditionModelVariant> variants, DataContext context) {
        for (int i = variants.size() - 1; i >= 0; i--) {
            ConditionModelVariant variant = variants.get(i);
            if (variant.supported && !variant.checker.isEmpty() && variant.checker.check(context)) return i + 1;
        }
        return -1;
    }
}

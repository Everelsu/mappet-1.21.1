package mchorse.mappet.client.renders;

import com.mojang.blaze3d.vertex.PoseStack;
import mchorse.mappet.api.morphs.MorphData;
import mchorse.mappet.tile.ConditionModelBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Renders MorphData (any vanilla/modded EntityType) on ConditionModelBlockEntity.
 */
public class ConditionModelBlockEntityRenderer implements BlockEntityRenderer<ConditionModelBlockEntity> {
    private final Map<ConditionModelBlockEntity, CachedEntity> cache = new WeakHashMap<>();

    public ConditionModelBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(ConditionModelBlockEntity be, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        MorphData morph = be.clientMorph();
        if (morph == null || morph.type != MorphData.MorphType.ENTITY || morph.entityId.isBlank()) {
            return;
        }
        Entity dummy = this.getOrCreateEntity(be, morph);
        if (dummy == null) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.0D, 0.5D);
        float s = Math.max(0.1F, morph.scale);
        poseStack.scale(s, s, s);
        Minecraft.getInstance().getEntityRenderDispatcher().render(dummy, 0.0D, 0.0D, 0.0D, 0.0F, partialTick, poseStack, buffer, packedLight);
        poseStack.popPose();
    }

    private Entity getOrCreateEntity(ConditionModelBlockEntity be, MorphData morph) {
        CachedEntity cached = this.cache.get(be);
        if (cached != null && cached.entityId.equals(morph.entityId) && cached.tag.equals(morph.entityNbt)) {
            return cached.entity;
        }
        if (be.getLevel() == null) {
            return null;
        }
        ResourceLocation rl = ResourceLocation.tryParse(morph.entityId);
        if (rl == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) {
            return null;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(rl);
        Entity created = type.create(be.getLevel());
        if (created != null && !morph.entityNbt.isEmpty()) {
            try {
                created.load(morph.entityNbt.copy());
            } catch (Exception ignored) {}
        }
        if (created != null) {
            this.cache.put(be, new CachedEntity(morph.entityId, morph.entityNbt.copy(), created));
        }
        return created;
    }

    private record CachedEntity(String entityId, net.minecraft.nbt.CompoundTag tag, Entity entity) {}
}

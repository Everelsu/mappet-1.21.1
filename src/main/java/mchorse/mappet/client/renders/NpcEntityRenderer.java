package mchorse.mappet.client.renders;

import com.mojang.blaze3d.vertex.PoseStack;
import mchorse.mappet.api.morphs.GeckoLibCompat;
import mchorse.mappet.api.morphs.MorphData;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Modular EntityNpc renderer supporting:
 * - PLAYER morphs (humanoid with custom skin & scale)
 * - ENTITY morphs (renders ANY vanilla or modded EntityType with synced rotations, hurt time, NBT & scale)
 */
public class NpcEntityRenderer extends HumanoidMobRenderer<EntityNpc, PlayerModel<EntityNpc>> {
    private static final ResourceLocation DEFAULT_SKIN =
            ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");

    private final Map<EntityNpc, CachedMorph> morphCache = new WeakHashMap<>();

    public NpcEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
    }

    @Override
    public void render(EntityNpc entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        MorphData morph = entity.getState().morph;
        if (morph != null && morph.type == MorphData.MorphType.GECKOLIB && GeckoLibCompat.isLoaded()) {
            if (GeckoLibMorphRenderer.render(entity, morph, entityYaw, partialTicks, poseStack, buffer, packedLight)) {
                if (this.shouldShowName(entity)) {
                    this.renderNameTag(entity, entity.getDisplayName(), poseStack, buffer, packedLight, partialTicks);
                }
                return;
            }
        }
        if (morph != null && morph.type == MorphData.MorphType.ENTITY && !morph.entityId.isBlank()) {
            Entity dummy = this.getOrCreateMorphEntity(entity, morph);
            if (dummy != null) {
                this.syncMorphState(entity, dummy);
                poseStack.pushPose();
                float s = Math.max(0.1F, morph.scale);
                poseStack.scale(s, s, s);
                EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
                dispatcher.render(dummy, 0.0D, 0.0D, 0.0D, entityYaw, partialTicks, poseStack, buffer, packedLight);
                poseStack.popPose();

                if (this.shouldShowName(entity)) {
                    this.renderNameTag(entity, entity.getDisplayName(), poseStack, buffer, packedLight, partialTicks);
                }
                return;
            }
        }
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    private Entity getOrCreateMorphEntity(EntityNpc npc, MorphData morph) {
        CachedMorph cached = this.morphCache.get(npc);
        if (cached != null && cached.entityId.equals(morph.entityId)) {
            return cached.entity;
        }
        ResourceLocation rl = ResourceLocation.tryParse(morph.entityId);
        if (rl == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(rl)) {
            return null;
        }
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(rl);
        Entity created = type.create(npc.level());
        if (created != null && !morph.entityNbt.isEmpty()) {
            try {
                created.load(morph.entityNbt.copy());
            } catch (Exception ignored) {}
        }
        if (created != null) {
            this.morphCache.put(npc, new CachedMorph(morph.entityId, created));
        }
        return created;
    }

    private void syncMorphState(EntityNpc npc, Entity target) {
        target.setPos(npc.getX(), npc.getY(), npc.getZ());
        target.xo = npc.xo;
        target.yo = npc.yo;
        target.zo = npc.zo;
        target.setYRot(npc.getYRot());
        target.yRotO = npc.yRotO;
        target.setXRot(npc.getXRot());
        target.xRotO = npc.xRotO;
        target.tickCount = npc.tickCount;
        target.setOnGround(npc.onGround());

        if (target instanceof LivingEntity living) {
            living.yBodyRot = npc.yBodyRot;
            living.yBodyRotO = npc.yBodyRotO;
            living.yHeadRot = npc.yHeadRot;
            living.yHeadRotO = npc.yHeadRotO;
            living.hurtTime = npc.hurtTime;
            living.deathTime = npc.deathTime;
            living.swingTime = npc.swingTime;
            living.swinging = npc.swinging;
        }
    }

    @Override
    protected void scale(EntityNpc entity, PoseStack poseStack, float partialTickTime) {
        MorphData morph = entity.getState().morph;
        float s = morph != null ? Math.max(0.1F, morph.scale) : 1.0F;
        poseStack.scale(s, s, s);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityNpc entity) {
        MorphData morph = entity.getState().morph;
        if (morph != null && !morph.skin.isBlank()) {
            ResourceLocation custom = ResourceLocation.tryParse(morph.skin);
            if (custom != null) {
                return custom;
            }
        }
        return DEFAULT_SKIN;
    }

    private record CachedMorph(String entityId, Entity entity) {}
}

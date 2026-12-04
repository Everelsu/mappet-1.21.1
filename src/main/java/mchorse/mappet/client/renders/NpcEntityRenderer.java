package mchorse.mappet.client.renders;

import com.mojang.blaze3d.vertex.PoseStack;
import mchorse.mappet.api.morphs.MorphData;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Default humanoid renderer for EntityNpc with scale and custom skin support via MorphData.
 */
public class NpcEntityRenderer extends HumanoidMobRenderer<EntityNpc, PlayerModel<EntityNpc>> {
    private static final ResourceLocation DEFAULT_SKIN =
            ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");

    public NpcEntityRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER), false), 0.5F);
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
}

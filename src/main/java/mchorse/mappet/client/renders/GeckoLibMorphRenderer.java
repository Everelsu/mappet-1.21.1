package mchorse.mappet.client.renders;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import mchorse.mappet.Mappet;
import mchorse.mappet.api.morphs.MorphData;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Isolated GeckoLib 4.7+ morph renderer.
 * MUST ONLY be referenced after checking {@link mchorse.mappet.api.morphs.GeckoLibCompat#isLoaded()}.
 */
public class GeckoLibMorphRenderer {
    private static final ResourceLocation FALLBACK_TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");

    private static final Map<Object, MorphAnimatable> CACHE = new WeakHashMap<>();
    private static GeoObjectRenderer<MorphAnimatable> renderer;

    public static boolean render(Object ownerKey, MorphData morph, float yaw, float partialTicks,
                                 PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (morph == null || morph.geoModel.isBlank()) {
            return false;
        }
        ResourceLocation modelLoc = ResourceLocation.tryParse(morph.geoModel);
        if (modelLoc == null) {
            return false;
        }
        ResourceLocation texLoc = !morph.geoTexture.isBlank() ? ResourceLocation.tryParse(morph.geoTexture) : null;
        if (texLoc == null) {
            texLoc = FALLBACK_TEXTURE;
        }
        ResourceLocation animLoc = !morph.geoAnimation.isBlank() && morph.geoAnimation.contains(":")
                ? ResourceLocation.tryParse(morph.geoAnimation) : null;
        String animName = (!morph.geoAnimation.isBlank() && !morph.geoAnimation.contains(":"))
                ? morph.geoAnimation : "";

        try {
            if (renderer == null) {
                renderer = new GeoObjectRenderer<>(new MorphGeoModel());
            }
            MorphAnimatable animatable = CACHE.computeIfAbsent(ownerKey, k -> new MorphAnimatable());
            animatable.modelLoc = modelLoc;
            animatable.textureLoc = texLoc;
            animatable.animLoc = animLoc;
            animatable.animName = animName;

            poseStack.pushPose();
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            float s = Math.max(0.1F, morph.scale);
            poseStack.scale(s, s, s);
            renderer.render(poseStack, animatable, buffer, null, null, packedLight, partialTicks);
            poseStack.popPose();
            return true;
        } catch (Throwable t) {
            Mappet.LOGGER.debug("GeckoLib morph render fallback for '{}': {}", morph.geoModel, t.getMessage());
            return false;
        }
    }

    private static class MorphAnimatable implements GeoAnimatable {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
        ResourceLocation modelLoc;
        ResourceLocation textureLoc = FALLBACK_TEXTURE;
        ResourceLocation animLoc;
        String animName = "";

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "mappet_morph", 0, state -> {
                if (this.animName != null && !this.animName.isEmpty() && this.animLoc != null) {
                    return state.setAndContinue(RawAnimation.begin().thenLoop(this.animName));
                }
                return PlayState.STOP;
            }));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return this.cache;
        }

        @Override
        public double getTick(Object object) {
            return System.currentTimeMillis() / 50.0D;
        }
    }

    private static class MorphGeoModel extends GeoModel<MorphAnimatable> {
        @Override
        public ResourceLocation getModelResource(MorphAnimatable animatable) {
            return animatable.modelLoc;
        }

        @Override
        public ResourceLocation getTextureResource(MorphAnimatable animatable) {
            return animatable.textureLoc;
        }

        @Override
        public ResourceLocation getAnimationResource(MorphAnimatable animatable) {
            return animatable.animLoc;
        }
    }
}

package mchorse.mappet;

import mchorse.mappet.api.huds.HudScene;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReforgedHudTest {
    @Test
    void preservesLegacyLayerTransformsAndMorphData() throws Exception {
        CompoundTag source = TagParser.parseTag("""
                {Fov:48f, Hide:1b, Global:1b, Morphs:[
                  {Ortho:1b, OrthoX:0.25f, OrthoY:0.75f, Expire:20,
                   Translate:[1f,2f,3f], Rotate:[15f,25f,35f], Scale:[1f,2f,1f],
                   Morph:{Name:"legacy.custom", BodyParts:[{Limb:"head"}]}}
                ]}
                """);
        HudScene scene = new HudScene();
        scene.deserializeNBT(source);

        assertEquals(48F, scene.fov);
        assertTrue(scene.hide && scene.global);
        HudScene.Layer layer = scene.layers.getFirst();
        assertTrue(layer.ortho);
        assertEquals(0.25F, layer.anchorX);
        assertEquals(0.75F, layer.anchorY);
        assertEquals(20, layer.expire);
        assertArrayEquals(new float[]{1F, 2F, 3F}, layer.translate);
        assertArrayEquals(new float[]{15F, 25F, 35F}, layer.rotate);
        assertArrayEquals(new float[]{1F, 2F, 1F}, layer.scale);

        layer.text = "New caption";
        CompoundTag saved = scene.serializeNBT().getList("Morphs", Tag.TAG_COMPOUND).getCompound(0);
        assertEquals("New caption", saved.getString("Text"));
        assertEquals(source.getList("Morphs", Tag.TAG_COMPOUND).getCompound(0).getCompound("Morph"), saved.getCompound("Morph"));
    }
}

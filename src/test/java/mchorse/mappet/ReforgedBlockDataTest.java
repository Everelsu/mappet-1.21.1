package mchorse.mappet;

import mchorse.mappet.api.expressions.ExpressionManager;
import mchorse.mappet.api.morphs.ConditionModelVariant;
import mchorse.mappet.api.regions.RegionShape;
import mchorse.mappet.api.states.States;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.TagParser;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReforgedBlockDataTest {
    @Test
    void selectsLastMatchingModelAndPreservesLegacyMorph() throws Exception {
        var oldStates = Mappet.states;
        var oldExpressions = Mappet.expressions;
        Mappet.states = new States();
        Mappet.expressions = new ExpressionManager();
        try {
            var fallback = new ConditionModelVariant(TagParser.parseTag("{checker:'1',morph:{Name:'minecraft:cow'}}"));
            var payload = TagParser.parseTag("""
                    {checker:{Mode:1,Condition:{Blocks:[{Type:'state',Id:'story',Comparison:2,Target:0,Value:1d}]}},
                     morph:{Name:'minecraft:pig',EntityData:{NoAI:1b},Private:123}}
                    """);
            var priority = new ConditionModelVariant(payload);
            var unsupported = new ConditionModelVariant(TagParser.parseTag(
                    "{checker:{Mode:1,Condition:{Blocks:[{Type:'unknown'}]}},morph:{Name:'minecraft:sheep'}}"));
            var context = new DataContext((MinecraftServer) null);
            var variants = List.of(fallback, priority, unsupported);
            assertEquals(1, ConditionModelVariant.select(variants, context));
            Mappet.states.setNumber("story", 1);
            assertEquals(2, ConditionModelVariant.select(variants, context));
            assertEquals("minecraft:pig", priority.morph.entityId);
            assertTrue(priority.morph.entityNbt.getBoolean("NoAI"));
            assertEquals(payload, priority.write());
            assertEquals(-1, ConditionModelVariant.select(List.of(unsupported), context));
        } finally {
            Mappet.states = oldStates;
            Mappet.expressions = oldExpressions;
        }
    }

    @Test
    void readsIndependentShapeOffsetsAndUsesOriginalBoundaries() throws Exception {
        Vec3 origin = new Vec3(10, 20, 30);
        RegionShape box = RegionShape.read(TagParser.parseTag("{Type:'box',PosX:4d,SizeX:1d,SizeY:2d,SizeZ:3d}"));
        RegionShape cylinder = RegionShape.read(TagParser.parseTag("{Type:'cylinder',PosZ:-6d,Horizontal:2d,Vertical:3d}"));
        RegionShape sphere = RegionShape.read(TagParser.parseTag("{Type:'sphere',PosZ:6d,Horizontal:2d,Vertical:3d}"));

        assertTrue(box.contains(origin, origin.add(4.5, 1, 0)));
        assertFalse(box.contains(origin, origin.add(5, 0, 0)));
        assertTrue(cylinder.contains(origin, origin.add(2, 0, -6)));
        assertFalse(cylinder.contains(origin, origin.add(0, 3, -6)));
        assertTrue(sphere.contains(origin, origin.add(0, 3, 6)));
        assertFalse(sphere.contains(origin, origin.add(2, 3, 6)));
        assertFalse(box.contains(origin, origin));
    }
}

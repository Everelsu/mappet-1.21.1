package mchorse.mappet.api.scripts.code;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Script wrapper around a Minecraft ray-trace HitResult (block or entity).
 */
public class ScriptRayTrace {
    private final HitResult result;

    public ScriptRayTrace(HitResult result) {
        this.result = result;
    }

    public boolean isMissed() {
        return this.result == null || this.result.getType() == HitResult.Type.MISS;
    }

    public boolean isBlock() {
        return this.result != null && this.result.getType() == HitResult.Type.BLOCK;
    }

    public boolean isEntity() {
        return this.result != null && this.result.getType() == HitResult.Type.ENTITY;
    }

    public ScriptVector getHitPosition() {
        return this.result != null ? new ScriptVector(this.result.getLocation()) : new ScriptVector(0, 0, 0);
    }

    public ScriptVector getBlock() {
        if (this.result instanceof BlockHitResult bhr) {
            BlockPos pos = bhr.getBlockPos();
            return new ScriptVector(pos.getX(), pos.getY(), pos.getZ());
        }
        return null;
    }

    public ScriptEntity getEntity() {
        if (this.result instanceof EntityHitResult ehr) {
            Entity e = ehr.getEntity();
            return ScriptWorld.wrap(e);
        }
        return null;
    }
}

package mchorse.mappet.api.scripts.code;

import mchorse.mappet.api.states.States;
import mchorse.mappet.capabilities.MappetAttachments;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Script wrapper around a Minecraft 1.21.1 Entity.
 */
public class ScriptEntity {
    protected final Entity entity;

    public ScriptEntity(Entity entity) {
        this.entity = entity;
    }

    public Entity getMinecraftEntity() {
        return this.entity;
    }

    public String getUniqueId() {
        return this.entity.getStringUUID();
    }

    public String getName() {
        return this.entity.getName().getString();
    }

    public ScriptVector getPosition() {
        return new ScriptVector(this.entity.position());
    }

    public void setPosition(double x, double y, double z) {
        this.entity.teleportTo(x, y, z);
    }

    public ScriptVector getMotion() {
        return new ScriptVector(this.entity.getDeltaMovement());
    }

    public void setMotion(double x, double y, double z) {
        this.entity.setDeltaMovement(new Vec3(x, y, z));
        this.entity.hurtMarked = true;
    }

    public ScriptVector getRotations() {
        return new ScriptVector(this.entity.getXRot(), this.entity.getYRot(), this.entity.getYHeadRot());
    }

    public void setRotations(float pitch, float yaw, float headYaw) {
        this.entity.setXRot(pitch);
        this.entity.setYRot(yaw);
        this.entity.setYHeadRot(headYaw);
    }

    public float getHealth() {
        return this.entity instanceof LivingEntity living ? living.getHealth() : 0.0F;
    }

    public void setHealth(float health) {
        if (this.entity instanceof LivingEntity living) {
            living.setHealth(health);
        }
    }

    public float getMaxHealth() {
        return this.entity instanceof LivingEntity living ? living.getMaxHealth() : 0.0F;
    }

    public void damage(float amount) {
        this.entity.hurt(this.entity.damageSources().generic(), amount);
    }

    public void kill() {
        this.entity.kill();
    }

    public boolean isAlive() {
        return this.entity.isAlive();
    }

    public boolean isSneaking() {
        return this.entity.isShiftKeyDown();
    }

    public boolean isSprinting() {
        return this.entity.isSprinting();
    }

    public States getStates() {
        return MappetAttachments.getStates(this.entity);
    }

    public ScriptRayTrace rayTrace(double maxDistance) {
        net.minecraft.world.phys.Vec3 eye = this.entity.getEyePosition();
        net.minecraft.world.phys.Vec3 look = this.entity.getViewVector(1.0F);
        net.minecraft.world.phys.Vec3 end = eye.add(look.scale(maxDistance));
        var blockHit = this.entity.level().clip(new net.minecraft.world.level.ClipContext(
                eye, end,
                net.minecraft.world.level.ClipContext.Block.OUTLINE,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                this.entity
        ));
        double bestDistSq = blockHit.getType() != net.minecraft.world.phys.HitResult.Type.MISS
                ? eye.distanceToSqr(blockHit.getLocation())
                : maxDistance * maxDistance;
        var aabb = this.entity.getBoundingBox().expandTowards(look.scale(maxDistance)).inflate(1.0D);
        var entityHit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(
                this.entity, eye, end, aabb, e -> !e.isSpectator() && e.isPickable(), bestDistSq);
        return new ScriptRayTrace(entityHit != null ? entityHit : blockHit);
    }
}

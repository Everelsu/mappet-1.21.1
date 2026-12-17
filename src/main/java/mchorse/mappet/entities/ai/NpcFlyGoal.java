package mchorse.mappet.entities.ai;

import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * 3D flying & hovering AI goal when `NpcState.canFly` is enabled.
 */
public class NpcFlyGoal extends Goal {
    private final EntityNpc npc;

    public NpcFlyGoal(EntityNpc npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        NpcState state = this.npc.getState();
        return state.canFly && !state.immovable;
    }

    @Override
    public void tick() {
        NpcState state = this.npc.getState();
        double speed = Math.max(0.15D, state.speed * 0.25D);
        Vec3 desired = null;

        LivingEntity target = this.npc.getTarget();
        if (target != null && target.isAlive()) {
            double hoverY = state.ranged ? target.getY() + 3.0D : target.getY() + 1.0D;
            desired = new Vec3(target.getX(), hoverY, target.getZ());
        } else if (state.hasPost) {
            desired = new Vec3(state.postPosition.getX() + 0.5, state.postPosition.getY() + 1.5, state.postPosition.getZ() + 0.5);
        }

        if (desired != null) {
            Vec3 diff = desired.subtract(this.npc.position());
            double dist = diff.length();
            if (dist > 1.5D) {
                Vec3 vel = diff.normalize().scale(Math.min(speed, dist * 0.2D));
                this.npc.setDeltaMovement(this.npc.getDeltaMovement().lerp(vel, 0.25D));
                this.npc.hurtMarked = true;
            } else {
                this.npc.setDeltaMovement(this.npc.getDeltaMovement().scale(0.8D));
            }
        } else {
            // Gentle hover damping
            this.npc.setDeltaMovement(this.npc.getDeltaMovement().scale(0.85D));
        }
    }
}

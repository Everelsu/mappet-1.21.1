package mchorse.mappet.entities.ai;

import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.EnumSet;

/**
 * Ranged combat AI goal: shoots arrows at hostile targets when `NpcState.ranged` is enabled.
 */
public class NpcRangedAttackGoal extends Goal {
    private final EntityNpc npc;
    private int cooldown = 0;

    public NpcRangedAttackGoal(EntityNpc npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        NpcState state = this.npc.getState();
        if (!state.ranged || state.damage <= 0.0F) {
            return false;
        }
        LivingEntity target = this.npc.getTarget();
        return target != null && target.isAlive()
                && this.npc.distanceToSqr(target) <= state.rangedDistance * state.rangedDistance;
    }

    @Override
    public void tick() {
        LivingEntity target = this.npc.getTarget();
        if (target == null) return;
        this.npc.getLookControl().setLookAt(target, 30.0F, 30.0F);

        if (this.cooldown > 0) {
            this.cooldown--;
            return;
        }

        if (this.npc.hasLineOfSight(target)) {
            NpcState state = this.npc.getState();
            Arrow arrow = new Arrow(this.npc.level(), this.npc, new ItemStack(Items.ARROW), null);
            double dx = target.getX() - this.npc.getX();
            double dy = target.getY(0.3333D) - arrow.getY();
            double dz = target.getZ() - this.npc.getZ();
            double horiz = Math.sqrt(dx * dx + dz * dz);
            arrow.setBaseDamage(Math.max(0.5D, state.damage));
            arrow.shoot(dx, dy + horiz * 0.2D, dz, 1.6F, 2.0F);
            this.npc.playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.0F);
            this.npc.level().addFreshEntity(arrow);
            this.cooldown = Math.max(5, state.rangedCooldown);
        }
    }
}

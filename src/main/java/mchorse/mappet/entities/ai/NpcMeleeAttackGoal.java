package mchorse.mappet.entities.ai;

import mchorse.mappet.MappetConfig;
import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;

/**
 * Melee attack goal for EntityNpc respecting NpcState speed, damage, and peacefulDamage config.
 */
public class NpcMeleeAttackGoal extends MeleeAttackGoal {
    private final EntityNpc npc;

    public NpcMeleeAttackGoal(EntityNpc npc) {
        super(npc, 1.1D, true);
        this.npc = npc;
    }

    @Override
    public boolean canUse() {
        NpcState state = this.npc.getState();
        if (state.immovable || state.damage <= 0.0F) {
            return false;
        }
        return super.canUse();
    }

    @Override
    protected void checkAndPerformAttack(LivingEntity target) {
        if (this.canPerformAttack(target)) {
            this.resetAttackCooldown();
            this.npc.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            NpcState state = this.npc.getState();
            boolean allowPeaceful = true;
            try {
                allowPeaceful = MappetConfig.NPCS_PEACEFUL_DAMAGE.get();
            } catch (IllegalStateException ignored) {}
            if (this.npc.level().getDifficulty() == Difficulty.PEACEFUL && !allowPeaceful) {
                return;
            }
            target.hurt(this.npc.damageSources().mobAttack(this.npc), Math.max(0.0F, state.damage));
        }
    }
}

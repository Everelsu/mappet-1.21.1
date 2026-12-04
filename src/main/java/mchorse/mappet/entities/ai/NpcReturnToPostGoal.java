package mchorse.mappet.entities.ai;

import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * Returns EntityNpc to its configured post position when it wanders outside postRadius.
 */
public class NpcReturnToPostGoal extends Goal {
    private final EntityNpc npc;

    public NpcReturnToPostGoal(EntityNpc npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        NpcState state = this.npc.getState();
        if (state.immovable || !state.hasPost || !state.patrol.isEmpty()) {
            return false;
        }
        BlockPos post = state.postPosition;
        double distSq = this.npc.distanceToSqr(post.getX() + 0.5, post.getY(), post.getZ() + 0.5);
        double r = Math.max(1.0F, state.postRadius);
        return distSq > r * r;
    }

    @Override
    public void start() {
        NpcState state = this.npc.getState();
        BlockPos post = state.postPosition;
        this.npc.getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, Math.max(0.5D, state.speed));
    }

    @Override
    public boolean canContinueToUse() {
        return !this.npc.getNavigation().isDone() && this.canUse();
    }
}

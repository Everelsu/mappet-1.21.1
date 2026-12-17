package mchorse.mappet.entities.ai;

import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * Follows a configured player name (`NpcState.follow`) while keeping a comfortable distance.
 */
public class NpcFollowGoal extends Goal {
    private final EntityNpc npc;
    private ServerPlayer target;

    public NpcFollowGoal(EntityNpc npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        NpcState state = this.npc.getState();
        if (state.immovable || state.follow.isBlank() || !(this.npc.level() instanceof ServerLevel sl)) {
            return false;
        }
        this.target = sl.getServer().getPlayerList().getPlayerByName(state.follow);
        if (this.target == null || !this.target.isAlive() || this.target.level() != this.npc.level()) {
            return false;
        }
        double distSq = this.npc.distanceToSqr(this.target);
        double maxDist = Math.max(4.0F, state.followDistance);
        return distSq > 9.0D && distSq <= maxDist * maxDist;
    }

    @Override
    public void tick() {
        if (this.target != null) {
            this.npc.getLookControl().setLookAt(this.target, 30.0F, 30.0F);
            if (this.npc.distanceToSqr(this.target) > 6.25D) {
                this.npc.getNavigation().moveTo(this.target, Math.max(0.6D, this.npc.getState().speed));
            } else {
                this.npc.getNavigation().stop();
            }
        }
    }

    @Override
    public boolean canContinueToUse() {
        return this.canUse();
    }
}

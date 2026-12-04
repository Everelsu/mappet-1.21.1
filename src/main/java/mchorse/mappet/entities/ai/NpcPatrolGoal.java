package mchorse.mappet.entities.ai;

import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;
import java.util.List;

/**
 * Patrol AI goal moving EntityNpc sequentially across its configured patrol waypoints.
 */
public class NpcPatrolGoal extends Goal {
    private final EntityNpc npc;
    private int index = 0;
    private int direction = 1;

    public NpcPatrolGoal(EntityNpc npc) {
        this.npc = npc;
        this.setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        NpcState state = this.npc.getState();
        return !state.immovable && !state.patrol.isEmpty();
    }

    @Override
    public void tick() {
        NpcState state = this.npc.getState();
        List<BlockPos> points = state.patrol;
        if (points.isEmpty()) return;
        if (this.index < 0 || this.index >= points.size()) {
            this.index = 0;
        }

        BlockPos target = points.get(this.index);
        double distSq = this.npc.distanceToSqr(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
        if (distSq <= 2.25D) {
            if (points.size() > 1) {
                if (state.patrolCirculate) {
                    this.index = (this.index + 1) % points.size();
                } else {
                    int next = this.index + this.direction;
                    if (next < 0 || next >= points.size()) {
                        this.direction = -this.direction;
                        next = this.index + this.direction;
                    }
                    this.index = Math.max(0, Math.min(points.size() - 1, next));
                }
            }
        } else if (this.npc.getNavigation().isDone()) {
            this.npc.getNavigation().moveTo(target.getX() + 0.5, target.getY(), target.getZ() + 0.5, Math.max(0.5D, state.speed));
        }
    }
}

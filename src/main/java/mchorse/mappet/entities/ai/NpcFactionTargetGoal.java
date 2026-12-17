package mchorse.mappet.entities.ai;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.factions.Faction;
import mchorse.mappet.api.factions.FactionAttitude;
import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.capabilities.MappetAttachments;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;

/**
 * Faction-aware target acquisition goal: attacks hostile players or hostile-faction NPCs.
 */
public class NpcFactionTargetGoal extends NearestAttackableTargetGoal<LivingEntity> {
    private final EntityNpc npc;

    public NpcFactionTargetGoal(EntityNpc npc) {
        super(npc, LivingEntity.class, 10, true, false, target -> isHostileTarget(npc, target));
        this.npc = npc;
    }

    @Override
    public boolean canUse() {
        NpcState state = this.npc.getState();
        if (state.immovable || state.damage <= 0.0F || state.faction.isBlank()) {
            return false;
        }
        return super.canUse();
    }

    public static boolean isHostileTarget(EntityNpc npc, LivingEntity target) {
        if (target == null || target == npc || !target.isAlive() || Mappet.factions == null) {
            return false;
        }
        NpcState state = npc.getState();
        if (state.faction.isBlank()) {
            return false;
        }
        Faction myFaction = Mappet.factions.load(state.faction);
        if (myFaction == null) {
            return false;
        }
        if (target instanceof ServerPlayer player) {
            if (player.isCreative() || player.isSpectator()) return false;
            var states = MappetAttachments.getStates(player);
            int score = states.hasFaction(state.faction) ? states.getFactionScore(state.faction) : myFaction.score;
            return myFaction.get(score) == FactionAttitude.AGGRESSIVE;
        }
        if (target instanceof EntityNpc otherNpc) {
            String otherFaction = otherNpc.getState().faction;
            return myFaction.getRelation(otherFaction) == FactionAttitude.AGGRESSIVE;
        }
        return false;
    }
}

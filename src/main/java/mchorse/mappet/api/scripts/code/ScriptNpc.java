package mchorse.mappet.api.scripts.code;

import mchorse.mappet.api.morphs.MorphData;
import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.entities.EntityNpc;
import net.minecraft.core.BlockPos;

/**
 * Script wrapper around EntityNpc.
 */
public class ScriptNpc extends ScriptEntity {
    private final EntityNpc npc;

    public ScriptNpc(EntityNpc npc) {
        super(npc);
        this.npc = npc;
    }

    public EntityNpc getMinecraftNpc() {
        return this.npc;
    }

    public String getNpcId() {
        return this.npc.getState().id;
    }

    public String getFaction() {
        return this.npc.getState().faction;
    }

    public void setFaction(String faction) {
        NpcState state = this.npc.getState().copy();
        state.faction = faction;
        this.npc.setState(state);
    }

    public void setNpcName(String name) {
        NpcState state = this.npc.getState().copy();
        state.name = name;
        this.npc.setState(state);
    }

    public void setMorphEntity(String entityId, float scale) {
        NpcState state = this.npc.getState().copy();
        state.morph.type = MorphData.MorphType.ENTITY;
        state.morph.entityId = entityId;
        state.morph.scale = scale;
        this.npc.setState(state);
    }

    public void setMorphPlayer(String skinTexture, float scale) {
        NpcState state = this.npc.getState().copy();
        state.morph.type = MorphData.MorphType.PLAYER;
        state.morph.skin = skinTexture;
        state.morph.scale = scale;
        this.npc.setState(state);
    }

    public void addPatrolPoint(int x, int y, int z) {
        NpcState state = this.npc.getState().copy();
        state.patrol.add(new BlockPos(x, y, z));
        this.npc.setState(state);
    }

    public void clearPatrol() {
        NpcState state = this.npc.getState().copy();
        state.patrol.clear();
        this.npc.setState(state);
    }

    public void setPost(int x, int y, int z, float radius) {
        NpcState state = this.npc.getState().copy();
        state.hasPost = true;
        state.postPosition = new BlockPos(x, y, z);
        state.postRadius = radius;
        this.npc.setState(state);
    }

    public void walkTo(double x, double y, double z, double speed) {
        this.npc.getNavigation().moveTo(x, y, z, speed);
    }
}

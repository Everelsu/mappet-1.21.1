package mchorse.mappet.api.npcs;

import mchorse.mappet.api.morphs.MorphData;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.utils.ICompoundSerializable;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/**
 * Serializable state configuration for an EntityNpc.
 */
public class NpcState implements ICompoundSerializable {
    public String id = "";
    public String stateName = "default";
    public String name = "";
    public String faction = "";

    public MorphData morph = new MorphData();

    public float maxHealth = 20.0F;
    public float health = 20.0F;
    public float speed = 1.0F;
    public float damage = 2.0F;
    public float followDistance = 32.0F;
    public boolean invulnerable = false;
    public boolean immovable = false;
    public boolean lookAtPlayer = true;
    public boolean lookAround = true;
    public boolean canPickUpLoot = false;
    public boolean canBeSteered = false;
    public boolean hasPost = false;
    public BlockPos postPosition = BlockPos.ZERO;
    public float postRadius = 1.0F;
    public String follow = "";
    public boolean respawn = false;
    public int respawnDelay = 100;
    public boolean respawnSaveUUID = false;
    public boolean canFly = false;
    public boolean ranged = false;
    public float rangedDistance = 24.0F;
    public int rangedCooldown = 25;

    public final List<BlockPos> patrol = new ArrayList<>();
    public boolean patrolCirculate = false;

    public Trigger triggerInteract = new Trigger();
    public Trigger triggerDamaged = new Trigger();
    public Trigger triggerDied = new Trigger();
    public Trigger triggerTick = new Trigger();
    public Trigger triggerInitialize = new Trigger();

    public NpcState copy() {
        NpcState copy = new NpcState();
        copy.deserializeNBT(this.serializeNBT());
        return copy;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Id", this.id);
        tag.putString("StateName", this.stateName);
        tag.putString("Name", this.name);
        tag.putString("Faction", this.faction);
        tag.put("Morph", this.morph.serializeNBT());

        tag.putFloat("MaxHealth", this.maxHealth);
        tag.putFloat("Health", this.health);
        tag.putFloat("Speed", this.speed);
        tag.putFloat("Damage", this.damage);
        tag.putFloat("FollowDistance", this.followDistance);
        tag.putBoolean("Invulnerable", this.invulnerable);
        tag.putBoolean("Immovable", this.immovable);
        tag.putBoolean("LookAtPlayer", this.lookAtPlayer);
        tag.putBoolean("LookAround", this.lookAround);
        tag.putBoolean("CanPickUpLoot", this.canPickUpLoot);
        tag.putBoolean("CanBeSteered", this.canBeSteered);
        tag.putBoolean("HasPost", this.hasPost);
        tag.putLong("PostPosition", this.postPosition.asLong());
        tag.putFloat("PostRadius", this.postRadius);
        if (!this.follow.isEmpty()) tag.putString("Follow", this.follow);
        tag.putBoolean("Respawn", this.respawn);
        tag.putInt("RespawnDelay", this.respawnDelay);
        tag.putBoolean("RespawnSaveUUID", this.respawnSaveUUID);
        tag.putBoolean("CanFly", this.canFly);
        tag.putBoolean("Ranged", this.ranged);
        tag.putFloat("RangedDistance", this.rangedDistance);
        tag.putInt("RangedCooldown", this.rangedCooldown);

        ListTag patrolList = new ListTag();
        for (BlockPos pos : this.patrol) {
            CompoundTag p = new CompoundTag();
            p.putInt("X", pos.getX());
            p.putInt("Y", pos.getY());
            p.putInt("Z", pos.getZ());
            patrolList.add(p);
        }
        tag.put("Patrol", patrolList);
        tag.putBoolean("PatrolCirculate", this.patrolCirculate);

        if (!this.triggerInteract.isEmpty()) tag.put("TriggerInteract", this.triggerInteract.serializeNBT());
        if (!this.triggerDamaged.isEmpty()) tag.put("TriggerDamaged", this.triggerDamaged.serializeNBT());
        if (!this.triggerDied.isEmpty()) tag.put("TriggerDied", this.triggerDied.serializeNBT());
        if (!this.triggerTick.isEmpty()) tag.put("TriggerTick", this.triggerTick.serializeNBT());
        if (!this.triggerInitialize.isEmpty()) tag.put("TriggerInitialize", this.triggerInitialize.serializeNBT());

        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.id = tag.getString("Id");
        this.stateName = tag.contains("StateName") ? tag.getString("StateName") : "default";
        this.name = tag.getString("Name");
        this.faction = tag.getString("Faction");
        if (tag.contains("Morph")) this.morph.deserializeNBT(tag.getCompound("Morph"));

        this.maxHealth = tag.contains("MaxHealth") ? tag.getFloat("MaxHealth") : 20.0F;
        this.health = tag.contains("Health") ? tag.getFloat("Health") : this.maxHealth;
        this.speed = tag.contains("Speed") ? tag.getFloat("Speed") : 1.0F;
        this.damage = tag.contains("Damage") ? tag.getFloat("Damage") : 2.0F;
        this.followDistance = tag.contains("FollowDistance") ? tag.getFloat("FollowDistance") : 32.0F;
        this.invulnerable = tag.getBoolean("Invulnerable");
        this.immovable = tag.getBoolean("Immovable");
        this.lookAtPlayer = !tag.contains("LookAtPlayer") || tag.getBoolean("LookAtPlayer");
        this.lookAround = !tag.contains("LookAround") || tag.getBoolean("LookAround");
        this.canPickUpLoot = tag.getBoolean("CanPickUpLoot");
        this.canBeSteered = tag.getBoolean("CanBeSteered");
        this.hasPost = tag.getBoolean("HasPost");
        this.postPosition = tag.contains("PostPosition") ? BlockPos.of(tag.getLong("PostPosition")) : BlockPos.ZERO;
        this.postRadius = tag.contains("PostRadius") ? tag.getFloat("PostRadius") : 1.0F;
        this.follow = tag.getString("Follow");
        this.respawn = tag.getBoolean("Respawn");
        this.respawnDelay = tag.contains("RespawnDelay") ? Math.max(1, tag.getInt("RespawnDelay")) : 100;
        this.respawnSaveUUID = tag.getBoolean("RespawnSaveUUID");
        this.canFly = tag.getBoolean("CanFly");
        this.ranged = tag.getBoolean("Ranged");
        this.rangedDistance = tag.contains("RangedDistance") ? tag.getFloat("RangedDistance") : 24.0F;
        this.rangedCooldown = tag.contains("RangedCooldown") ? Math.max(5, tag.getInt("RangedCooldown")) : 25;

        this.patrol.clear();
        ListTag patrolList = tag.getList("Patrol", Tag.TAG_COMPOUND);
        for (int i = 0; i < patrolList.size(); i++) {
            CompoundTag p = patrolList.getCompound(i);
            this.patrol.add(new BlockPos(p.getInt("X"), p.getInt("Y"), p.getInt("Z")));
        }
        this.patrolCirculate = tag.getBoolean("PatrolCirculate");

        if (tag.contains("TriggerInteract")) this.triggerInteract.deserializeNBT(tag.getCompound("TriggerInteract"));
        if (tag.contains("TriggerDamaged")) this.triggerDamaged.deserializeNBT(tag.getCompound("TriggerDamaged"));
        if (tag.contains("TriggerDied")) this.triggerDied.deserializeNBT(tag.getCompound("TriggerDied"));
        if (tag.contains("TriggerTick")) this.triggerTick.deserializeNBT(tag.getCompound("TriggerTick"));
        if (tag.contains("TriggerInitialize")) this.triggerInitialize.deserializeNBT(tag.getCompound("TriggerInitialize"));
    }
}

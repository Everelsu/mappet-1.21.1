package mchorse.mappet.entities;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.npcs.NpcState;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.entities.ai.NpcFactionTargetGoal;
import mchorse.mappet.entities.ai.NpcFlyGoal;
import mchorse.mappet.entities.ai.NpcFollowGoal;
import mchorse.mappet.entities.ai.NpcMeleeAttackGoal;
import mchorse.mappet.entities.ai.NpcPatrolGoal;
import mchorse.mappet.entities.ai.NpcRangedAttackGoal;
import mchorse.mappet.entities.ai.NpcReturnToPostGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Mappet customizable NPC entity for Minecraft 1.21.1.
 */
public class EntityNpc extends PathfinderMob {
    private static final EntityDataAccessor<CompoundTag> DATA_STATE =
            SynchedEntityData.defineId(EntityNpc.class, EntityDataSerializers.COMPOUND_TAG);

    private NpcState state = new NpcState();
    private boolean initialized = false;

    public EntityNpc(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.ATTACK_DAMAGE, 2.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, new CompoundTag());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new NpcRangedAttackGoal(this));
        this.goalSelector.addGoal(1, new NpcMeleeAttackGoal(this));
        this.goalSelector.addGoal(2, new NpcFlyGoal(this));
        this.goalSelector.addGoal(2, new NpcFollowGoal(this));
        this.goalSelector.addGoal(3, new NpcPatrolGoal(this));
        this.goalSelector.addGoal(4, new NpcReturnToPostGoal(this));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NpcFactionTargetGoal(this));
    }

    public NpcState getState() {
        if (this.level().isClientSide) {
            CompoundTag synced = this.entityData.get(DATA_STATE);
            if (!synced.isEmpty()) {
                this.state.deserializeNBT(synced);
            }
        }
        return this.state;
    }

    public void setState(NpcState newState) {
        this.state = newState != null ? newState.copy() : new NpcState();
        this.applyState();
        if (!this.level().isClientSide) {
            this.entityData.set(DATA_STATE, this.state.serializeNBT());
        }
    }

    private void applyState() {
        if (!this.state.name.isEmpty()) {
            this.setCustomName(Component.literal(this.state.name));
            this.setCustomNameVisible(true);
        } else {
            this.setCustomName(null);
            this.setCustomNameVisible(false);
        }

        AttributeInstance maxHealthAttr = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealthAttr != null) {
            maxHealthAttr.setBaseValue(Math.max(1.0F, this.state.maxHealth));
            this.setHealth(Math.min(this.state.health > 0 ? this.state.health : this.state.maxHealth, this.getMaxHealth()));
        }

        AttributeInstance speedAttr = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speedAttr != null) {
            speedAttr.setBaseValue(0.25D * Math.max(0.0F, this.state.speed));
        }

        AttributeInstance damageAttr = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damageAttr != null) {
            damageAttr.setBaseValue(Math.max(0.0F, this.state.damage));
        }

        this.setInvulnerable(this.state.invulnerable);
        this.setCanPickUpLoot(this.state.canPickUpLoot);
        this.setNoAi(this.state.immovable);
        this.setNoGravity(this.state.canFly);
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        if (this.state.canFly) {
            return false;
        }
        return super.causeFallDamage(fallDistance, multiplier, source);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.level() instanceof ServerLevel) {
            if (!this.initialized) {
                this.initialized = true;
                if (!this.state.triggerInitialize.isEmpty()) {
                    this.state.triggerInitialize.trigger(new DataContext(this));
                }
            }
            if (!this.state.triggerTick.isEmpty()) {
                this.state.triggerTick.trigger(new DataContext(this));
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && !this.level().isClientSide) {
            if (!this.state.triggerInteract.isEmpty()) {
                this.state.triggerInteract.trigger(new DataContext(this, player));
                return InteractionResult.SUCCESS;
            }
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.state.invulnerable && !source.isCreativePlayer()) {
            return false;
        }
        boolean result = super.hurt(source, amount);
        if (result && !this.level().isClientSide && !this.state.triggerDamaged.isEmpty()) {
            this.state.triggerDamaged.trigger(new DataContext(this, source.getEntity()));
        }
        return result;
    }

    @Override
    public void die(DamageSource cause) {
        super.die(cause);
        if (!this.level().isClientSide) {
            if (!this.state.triggerDied.isEmpty()) {
                this.state.triggerDied.trigger(new DataContext(this, cause.getEntity()));
            }
            if (Mappet.npcRespawns != null) {
                Mappet.npcRespawns.scheduleRespawn(this);
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.put("MappetState", this.state.serializeNBT());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("MappetState")) {
            this.state.deserializeNBT(tag.getCompound("MappetState"));
            this.applyState();
            if (!this.level().isClientSide) {
                this.entityData.set(DATA_STATE, this.state.serializeNBT());
            }
        }
    }
}

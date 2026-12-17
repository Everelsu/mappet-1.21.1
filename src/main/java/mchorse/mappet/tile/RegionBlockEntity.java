package mchorse.mappet.tile;

import mchorse.mappet.MappetRegistries;
import mchorse.mappet.Mappet;
import mchorse.mappet.api.conditions.Checker;
import mchorse.mappet.api.regions.RegionShape;
import mchorse.mappet.api.states.States;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.ReforgedGraphData;
import mchorse.mappet.capabilities.MappetAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class RegionBlockEntity extends BlockEntity {
    public final Trigger onEnter = new Trigger();
    public final Trigger onExit = new Trigger();
    public final Trigger onTick = new Trigger();
    public boolean checkEntities;
    public String enabled = "";
    public Shape shape = Shape.BOX;
    public double radiusX = 3.0;
    public double radiusY = 3.0;
    public double radiusZ = 3.0;
    public int update = 5;
    private int delay;
    private final Checker enabledChecker = new Checker();
    private boolean supportedChecker = true;
    private Tag enabledSource = new CompoundTag();
    private boolean writeState;
    private String stateId = "";
    private int target;
    private boolean additive = true;
    private boolean once;
    private CompoundTag legacyRegion = new CompoundTag();
    private ListTag shapeData = new ListTag();
    private final List<RegionShape> shapes = new ArrayList<>();

    private static final long ENTERED = Long.MIN_VALUE;
    private final Map<UUID, Long> inside = new HashMap<>();
    private int tickCounter = 0;

    public RegionBlockEntity(BlockPos pos, BlockState state) {
        super(MappetRegistries.REGION_BE.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RegionBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        Vec3 origin = Vec3.atCenterOf(pos);
        long now = level.getGameTime();
        if (++be.tickCounter >= Math.max(1, be.update)) {
            be.tickCounter = 0;
            be.scan(serverLevel, pos, origin, now);
        }

        if (be.delay == 0) return;
        var iterator = be.inside.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            if (entry.getValue() == ENTERED || now < entry.getValue()) continue;
            Entity entity = serverLevel.getEntity(entry.getKey());
            if (entity == null || !be.containsEntity(origin, entity) || !be.canEnter(entity, context(entity, pos))) {
                iterator.remove();
                continue;
            }
            entry.setValue(ENTERED);
            be.enter(entity, context(entity, pos));
        }
    }

    private void scan(ServerLevel level, BlockPos pos, Vec3 origin, long now) {
        AABB bounds = this.bounds(origin);
        Iterable<? extends Entity> candidates = this.checkEntities
                ? level.getEntities((Entity) null, bounds, Entity::isAlive) : level.players();
        Map<UUID, Long> current = new HashMap<>();
        for (Entity entity : candidates) {
            if (!this.containsEntity(origin, entity)) continue;
            UUID id = entity.getUUID();
            boolean known = this.inside.containsKey(id);
            DataContext data = context(entity, pos);
            if (!this.isEnabled(data)) {
                if (this.inside.getOrDefault(id, 0L) == ENTERED) current.put(id, ENTERED);
                continue;
            }
            if (!known && !this.passesOnce(entity)) continue;
            long entered = this.inside.getOrDefault(id, this.delay > 0 ? now + this.delay : ENTERED);
            current.put(id, entered);
            if (!known && entered == ENTERED) this.enter(entity, data);
            if (!data.isCanceled() && !this.onTick.isEmpty()) this.onTick.trigger(data);
        }

        for (var entry : this.inside.entrySet()) {
            if (entry.getValue() != ENTERED || current.containsKey(entry.getKey())) continue;
            Entity entity = level.getEntity(entry.getKey());
            if (entity == null) entity = level.getServer().getPlayerList().getPlayer(entry.getKey());
            if (entity == null) continue;
            if (this.writeState && !this.additive && !this.stateId.isBlank()) this.states(entity).reset(this.stateId);
            if (!this.onExit.isEmpty()) this.onExit.trigger(context(entity, pos));
        }
        this.inside.clear();
        this.inside.putAll(current);
    }

    private boolean canEnter(Entity entity, DataContext data) {
        return this.isEnabled(data) && this.passesOnce(entity);
    }

    private boolean passesOnce(Entity entity) {
        return !this.once || this.stateId.isBlank() || !this.states(entity).has(this.stateId);
    }

    private boolean isEnabled(DataContext data) {
        return this.supportedChecker
                && (this.enabled.isBlank() || Mappet.expressions != null && Mappet.expressions.evalBoolean(this.enabled, data))
                && (this.enabledChecker.isEmpty() || this.enabledChecker.check(data));
    }

    private void enter(Entity entity, DataContext data) {
        if (this.writeState && !this.stateId.isBlank()) {
            States states = this.states(entity);
            if (this.additive) states.add(this.stateId, 1);
            else states.setNumber(this.stateId, 1);
        }
        if (!this.onEnter.isEmpty()) this.onEnter.trigger(data);
    }

    private States states(Entity entity) {
        return this.target == 0 ? Mappet.states : MappetAttachments.getStates(entity);
    }

    private AABB bounds(Vec3 origin) {
        if (this.shapes.isEmpty()) return this.legacyBounds(origin);
        AABB result = this.shapes.getFirst().bounds(origin);
        for (int i = 1; i < this.shapes.size(); i++) result = result.minmax(this.shapes.get(i).bounds(origin));
        return result;
    }

    private AABB legacyBounds(Vec3 origin) {
        return new AABB(origin.x - this.radiusX, origin.y - this.radiusY, origin.z - this.radiusZ,
                origin.x + this.radiusX, origin.y + this.radiusY, origin.z + this.radiusZ);
    }

    private boolean containsEntity(Vec3 origin, Entity entity) {
        if (!entity.isAlive() || entity.isSpectator()) return false;
        AABB box = entity.getBoundingBox();
        if (!this.shapes.isEmpty()) {
            for (RegionShape part : this.shapes) {
                if (part.contains(origin, box.getCenter())) return true;
            }
            return false;
        }
        return this.legacyBounds(origin).intersects(box) && this.contains(origin, box.getCenter());
    }

    private static DataContext context(Entity entity, BlockPos pos) {
        return new DataContext(entity).setPos(pos).set("x", pos.getX()).set("y", pos.getY()).set("z", pos.getZ());
    }

    boolean contains(Vec3 center, Vec3 point) {
        if (this.shape == Shape.BOX) return true;
        double x = scaled(point.x - center.x, this.radiusX);
        double y = scaled(point.y - center.y, this.radiusY);
        double z = scaled(point.z - center.z, this.radiusZ);
        return this.shape == Shape.ELLIPSOID ? x * x + y * y + z * z <= 1 : Math.abs(y) <= 1 && x * x + z * z <= 1;
    }

    private static double scaled(double distance, double radius) {
        return radius > 0 ? distance / radius : distance == 0 ? 0 : Double.POSITIVE_INFINITY;
    }

    public enum Shape { BOX, ELLIPSOID, CYLINDER }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("OnEnter", this.onEnter.serializeNBT());
        tag.put("OnExit", this.onExit.serializeNBT());
        tag.put("OnTick", this.onTick.serializeNBT());
        tag.putString("Enabled", this.enabled);
        tag.putString("Shape", this.shape.name());
        tag.putBoolean("CheckEntities", this.checkEntities);
        tag.putDouble("RadiusX", this.radiusX);
        tag.putDouble("RadiusY", this.radiusY);
        tag.putDouble("RadiusZ", this.radiusZ);
        tag.putInt("Update", this.update);
        tag.putInt("Delay", this.delay);
        tag.putBoolean("WriteState", this.writeState);
        tag.putString("State", this.stateId);
        tag.putInt("Target", this.target);
        tag.putBoolean("Additive", this.additive);
        tag.putBoolean("Once", this.once);
        tag.put("Shapes", this.shapeData.copy());
        tag.put("EnabledChecker", this.enabledSource.copy());
        if (!this.legacyRegion.isEmpty()) tag.put("Region", this.legacyRegion.copy());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.legacyRegion = tag.getCompound("Region").copy();
        boolean importLegacy = !this.legacyRegion.isEmpty() && !tag.contains("Shapes");
        CompoundTag source = importLegacy ? this.legacyRegion : tag;
        readTrigger(this.onEnter, source, "OnEnter", importLegacy);
        readTrigger(this.onExit, source, "OnExit", importLegacy);
        readTrigger(this.onTick, source, "OnTick", importLegacy);
        this.enabled = importLegacy ? "" : source.getString("Enabled");
        Tag condition = source.get(importLegacy ? "Enabled" : "EnabledChecker");
        this.enabledSource = condition instanceof StringTag string
                ? expressionTag(string.getAsString()) : source.getCompound(importLegacy ? "Enabled" : "EnabledChecker").copy();
        this.supportedChecker = this.enabledChecker.read(this.enabledSource);
        this.shape = mchorse.mappet.utils.EnumUtils.getValue(source.getString("Shape"), Shape.values(), Shape.BOX);
        this.checkEntities = source.getBoolean("CheckEntities");
        this.radiusX = Math.max(0, RegionShape.number(source, "RadiusX", 3));
        this.radiusY = Math.max(0, RegionShape.number(source, "RadiusY", 3));
        this.radiusZ = Math.max(0, RegionShape.number(source, "RadiusZ", 3));
        this.update = source.contains("Update") ? Math.max(1, source.getInt("Update")) : 5;
        this.delay = Math.max(0, source.getInt("Delay"));
        this.writeState = source.getBoolean("WriteState");
        this.stateId = source.getString("State").trim();
        this.target = source.getInt("Target");
        this.additive = !source.contains("Additive") || source.getBoolean("Additive");
        this.once = source.getBoolean("Once");
        this.shapeData = source.getList("Shapes", Tag.TAG_COMPOUND).copy();
        if (importLegacy && source.contains("Shape", Tag.TAG_COMPOUND)) {
            this.shapeData.clear();
            this.shapeData.add(source.getCompound("Shape").copy());
        }
        this.shapes.clear();
        for (int i = 0; i < this.shapeData.size(); i++) {
            RegionShape part = RegionShape.read(this.shapeData.getCompound(i));
            if (part != null) this.shapes.add(part);
        }
        if (this.delay == 0) this.inside.values().removeIf(value -> value != ENTERED);
    }

    private static CompoundTag expressionTag(String expression) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Mode", Checker.Mode.EXPRESSION.name());
        tag.putString("Expression", expression);
        return tag;
    }

    private static void readTrigger(Trigger trigger, CompoundTag source, String key, boolean legacy) {
        CompoundTag tag = source.getCompound(key);
        trigger.deserializeNBT(legacy ? ReforgedGraphData.readTrigger(tag) : tag);
    }
}

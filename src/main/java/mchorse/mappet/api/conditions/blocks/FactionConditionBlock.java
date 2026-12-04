package mchorse.mappet.api.conditions.blocks;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.factions.Faction;
import mchorse.mappet.api.factions.FactionAttitude;
import mchorse.mappet.api.states.States;
import mchorse.mappet.api.utils.Comparison;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.Target;
import mchorse.mappet.api.utils.TargetMode;
import mchorse.mappet.utils.EnumUtils;
import net.minecraft.nbt.CompoundTag;

public class FactionConditionBlock extends AbstractConditionBlock {
    public String id = "";
    public Target target = new Target(TargetMode.PLAYER);
    public Check check = Check.ATTITUDE;
    public FactionAttitude attitude = FactionAttitude.FRIENDLY;
    public Comparison comparison = new Comparison();

    @Override
    protected boolean evaluateBlock(DataContext context) {
        if (this.id.isBlank() || Mappet.factions == null) {
            return false;
        }
        States states = this.target.getStates(context);
        if (states == null) {
            return false;
        }
        Faction faction = Mappet.factions.load(this.id);
        int score = states.hasFaction(this.id) ? states.getFactionScore(this.id) : (faction != null ? faction.score : 0);

        if (this.check == Check.SCORE) {
            return this.comparison.compare(score);
        }
        if (faction == null) {
            return false;
        }
        return faction.get(score) == this.attitude;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("Id", this.id);
        tag.put("Target", this.target.serializeNBT());
        tag.putString("Check", this.check.name());
        tag.putString("Attitude", this.attitude.name());
        tag.put("Comparison", this.comparison.serializeNBT());
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.id = tag.getString("Id");
        if (tag.contains("Target")) this.target.deserializeNBT(tag.getCompound("Target"));
        this.check = EnumUtils.getValue(tag.getString("Check"), Check.values(), Check.ATTITUDE);
        this.attitude = EnumUtils.getValue(tag.getString("Attitude"), FactionAttitude.values(), FactionAttitude.FRIENDLY);
        if (tag.contains("Comparison")) this.comparison.deserializeNBT(tag.getCompound("Comparison"));
    }

    public enum Check {
        ATTITUDE, SCORE
    }
}

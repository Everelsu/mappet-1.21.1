package mchorse.mappet.api.data;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.utils.AbstractData;
import mchorse.mappet.capabilities.MappetAttachments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * World/player reset & state preset (port of mchorse.mappet.api.data.Data).
 */
public class Data extends AbstractData {
    public boolean clearInventory = false;
    public boolean clearGlobalStates = false;
    public boolean clearPlayerStates = false;
    public boolean clearQuests = false;
    public boolean resetHealth = false;
    public boolean resetHunger = false;
    public boolean teleport = false;
    public double x;
    public double y = 64;
    public double z;

    public void apply(ServerPlayer player, MinecraftServer server) {
        if (this.clearGlobalStates && Mappet.states != null) {
            Mappet.states.clear();
        }
        if (player == null) return;

        if (this.clearInventory) {
            player.getInventory().clearContent();
        }
        if (this.clearPlayerStates) {
            MappetAttachments.getStates(player).clear();
        }
        if (this.clearQuests) {
            MappetAttachments.getQuests(player).quests.clear();
        }
        if (this.resetHealth) {
            player.setHealth(player.getMaxHealth());
        }
        if (this.resetHunger) {
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(5.0F);
        }
        if (this.teleport) {
            player.teleportTo(this.x, this.y, this.z);
        }
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("ClearInventory", this.clearInventory);
        tag.putBoolean("ClearGlobalStates", this.clearGlobalStates);
        tag.putBoolean("ClearPlayerStates", this.clearPlayerStates);
        tag.putBoolean("ClearQuests", this.clearQuests);
        tag.putBoolean("ResetHealth", this.resetHealth);
        tag.putBoolean("ResetHunger", this.resetHunger);
        tag.putBoolean("Teleport", this.teleport);
        tag.putDouble("X", this.x);
        tag.putDouble("Y", this.y);
        tag.putDouble("Z", this.z);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.clearInventory = tag.getBoolean("ClearInventory");
        this.clearGlobalStates = tag.getBoolean("ClearGlobalStates");
        this.clearPlayerStates = tag.getBoolean("ClearPlayerStates");
        this.clearQuests = tag.getBoolean("ClearQuests");
        this.resetHealth = tag.getBoolean("ResetHealth");
        this.resetHunger = tag.getBoolean("ResetHunger");
        this.teleport = tag.getBoolean("Teleport");
        this.x = tag.getDouble("X");
        this.y = tag.contains("Y") ? tag.getDouble("Y") : 64.0;
        this.z = tag.getDouble("Z");
    }
}

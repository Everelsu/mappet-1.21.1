package mchorse.mappet.api.scripts.code;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.factions.Faction;
import mchorse.mappet.api.quests.Quest;
import mchorse.mappet.api.quests.Quests;
import mchorse.mappet.api.ui.UI;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.capabilities.MappetAttachments;
import mchorse.mappet.network.MappetNetwork;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Script wrapper around a Minecraft 1.21.1 ServerPlayer.
 */
public class ScriptPlayer extends ScriptEntity {
    private final ServerPlayer player;

    public ScriptPlayer(ServerPlayer player) {
        super(player);
        this.player = player;
    }

    public ServerPlayer getMinecraftPlayer() {
        return this.player;
    }

    public void send(String message) {
        this.player.sendSystemMessage(Component.literal(message));
    }

    public void sendActionBar(String message) {
        this.player.displayClientMessage(Component.literal(message), true);
    }

    public int getGameMode() {
        return this.player.gameMode.getGameModeForPlayer().getId();
    }

    public void setGameMode(int mode) {
        GameType type = GameType.byId(mode);
        this.player.setGameMode(type);
    }

    public ItemStack getMainItem() {
        return this.player.getMainHandItem();
    }

    public ItemStack getOffItem() {
        return this.player.getOffhandItem();
    }

    public ScriptInventory getInventory() {
        return new ScriptInventory(this.player.getInventory());
    }

    public boolean giveItem(String itemId, int count) {
        ResourceLocation rl = ResourceLocation.tryParse(itemId);
        if (rl == null) {
            return false;
        }
        Item item = BuiltInRegistries.ITEM.get(rl);
        return this.player.getInventory().add(new ItemStack(item, Math.max(1, count)));
    }

    public int getExperienceLevel() {
        return this.player.experienceLevel;
    }

    public void setExperienceLevel(int level) {
        this.player.setExperienceLevels(level);
    }

    public float getHunger() {
        return this.player.getFoodData().getFoodLevel();
    }

    public void setHunger(int foodLevel) {
        this.player.getFoodData().setFoodLevel(foodLevel);
    }

    /* Quests */

    public Quests getQuests() {
        return MappetAttachments.getQuests(this.player);
    }

    public boolean addQuest(String questId) {
        if (Mappet.quests == null) return false;
        Quest quest = Mappet.quests.load(questId);
        return quest != null && this.getQuests().add(quest, this.player);
    }

    public boolean completeQuest(String questId) {
        return this.getQuests().complete(questId, this.player);
    }

    public boolean declineQuest(String questId) {
        return this.getQuests().decline(questId, this.player);
    }

    /* Factions */

    public int getFactionScore(String factionId) {
        return MappetAttachments.getStates(this.player).getFactionScore(factionId);
    }

    public void setFactionScore(String factionId, int score) {
        MappetAttachments.getStates(this.player).setFactionScore(factionId, score);
    }

    public void addFactionScore(String factionId, int delta) {
        Faction faction = Mappet.factions != null ? Mappet.factions.load(factionId) : null;
        int def = faction != null ? faction.score : 0;
        MappetAttachments.getStates(this.player).addFactionScore(factionId, delta, def);
    }

    /* Dialogues & Custom UI */

    public boolean openDialogue(String dialogueId) {
        return Mappet.dialogues != null && Mappet.dialogues.open(this.player, dialogueId, new DataContext(this.player));
    }

    public void openUI(UI ui) {
        if (ui == null) return;
        if (Mappet.uis != null) {
            Mappet.uis.track(this.player, ui);
        }
        PacketDistributor.sendToPlayer(this.player, new MappetNetwork.OpenScriptUIPayload(ui.serializeNBT()));
    }

    public void closeUI() {
        if (Mappet.uis != null) {
            Mappet.uis.close(this.player);
        }
        PacketDistributor.sendToPlayer(this.player, new MappetNetwork.CloseScreenPayload());
    }

    public boolean openCrafting(String tableId) {
        if (Mappet.crafting == null) return false;
        var table = Mappet.crafting.load(tableId);
        if (table == null) return false;
        PacketDistributor.sendToPlayer(this.player, new MappetNetwork.OpenCraftingPayload(tableId, table.serializeNBT()));
        return true;
    }

    public boolean setupHUD(String id) { return Mappet.huds != null && Mappet.huds.setup(this.player, id, false); }

    public void closeHUD(String id) { if (Mappet.huds != null) Mappet.huds.close(this.player, id); }

    public void closeAllHUD() { this.closeHUD("*"); }

    public void changeHUDMorph(String id, int index, net.minecraft.nbt.CompoundTag morph) {
        if (Mappet.huds != null) Mappet.huds.changeMorph(this.player, id, index, morph);
    }

    public void showHud(String id, String text, int x, int y, int color) {
        this.showHud(id, text, x, y, color, 0x88000000);
    }

    public void showHud(String id, String text, int x, int y, int color, int background) {
        PacketDistributor.sendToPlayer(this.player, new MappetNetwork.HudOverlayPayload(false, id, text, x, y, color, background));
    }

    public void closeHud(String id) {
        PacketDistributor.sendToPlayer(this.player, new MappetNetwork.HudOverlayPayload(true, id, "", 0, 0, 0, 0));
    }
}

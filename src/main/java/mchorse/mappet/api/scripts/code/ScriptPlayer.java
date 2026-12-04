package mchorse.mappet.api.scripts.code;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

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
}

package mchorse.mappet.events;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.quests.Quest;
import mchorse.mappet.api.quests.Quests;
import mchorse.mappet.api.quests.objectives.AbstractObjective;
import mchorse.mappet.api.quests.objectives.KillObjective;
import mchorse.mappet.api.triggers.Trigger;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.capabilities.MappetAttachments;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles gameplay events for Mappet quests and global server triggers (ServerSettings).
 */
public class MappetEventHandler {
    private void fireGlobal(String key, DataContext ctx) {
        if (Mappet.settings == null) return;
        Trigger trigger = Mappet.settings.getTrigger(key);
        if (!trigger.isEmpty()) {
            trigger.trigger(ctx);
        }
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            this.fireGlobal("player_login", new DataContext(player));
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            this.fireGlobal("player_logout", new DataContext(player));
        }
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            this.fireGlobal("player_respawn", new DataContext(player));
        }
    }

    @SubscribeEvent
    public void onServerChat(ServerChatEvent event) {
        DataContext ctx = new DataContext(event.getPlayer());
        ctx.set("message", event.getRawText());
        this.fireGlobal("player_chat", ctx);
        if (ctx.isCanceled()) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player) {
            DataContext ctx = new DataContext(player).setPos(event.getPos());
            ctx.set("x", event.getPos().getX());
            ctx.set("y", event.getPos().getY());
            ctx.set("z", event.getPos().getZ());
            this.fireGlobal("block_break", ctx);
            if (ctx.isCanceled()) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onBlockPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            DataContext ctx = new DataContext(player).setPos(event.getPos());
            ctx.set("x", event.getPos().getX());
            ctx.set("y", event.getPos().getY());
            ctx.set("z", event.getPos().getZ());
            this.fireGlobal("block_place", ctx);
            if (ctx.isCanceled()) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide) {
            return;
        }
        DataContext deathCtx = new DataContext(event.getEntity(), event.getSource().getEntity());
        this.fireGlobal("entity_death", deathCtx);

        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            Quests quests = MappetAttachments.getQuests(player);
            boolean updated = false;
            for (Quest quest : quests.quests.values()) {
                for (AbstractObjective obj : quest.objectives) {
                    if (obj instanceof KillObjective kill && kill.recordKill(event.getEntity())) {
                        updated = true;
                        player.displayClientMessage(Component.literal(kill.stringify(player)), true);
                    }
                }
            }
            if (updated) {
                this.checkInstantQuests(player, quests);
            }
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % 20 == 0) {
            Quests quests = MappetAttachments.getQuests(player);
            if (!quests.quests.isEmpty()) {
                this.checkInstantQuests(player, quests);
            }
        }
    }

    private void checkInstantQuests(ServerPlayer player, Quests quests) {
        List<String> toComplete = new ArrayList<>();
        for (Quest quest : quests.quests.values()) {
            if (quest.instant && quest.isComplete(player)) {
                toComplete.add(quest.getId());
            }
        }
        for (String id : toComplete) {
            if (quests.complete(id, player)) {
                player.sendSystemMessage(Component.literal("Quest completed: " + id));
            }
        }
    }
}

package mchorse.mappet.client;

import mchorse.mappet.api.ui.UI;
import mchorse.mappet.client.gui.BlockEditorScreen;
import mchorse.mappet.client.gui.TriggerEmitterScreen;
import mchorse.mappet.network.BlockEditorNetwork;
import mchorse.mappet.network.MappetNetwork;
import mchorse.mappet.client.gui.ClientHudOverlay;
import mchorse.mappet.client.gui.ClientHudScenes;
import mchorse.mappet.client.gui.CraftingScreen;
import mchorse.mappet.client.gui.DialogueScreen;
import mchorse.mappet.client.gui.MappetDashboardScreen;
import mchorse.mappet.client.gui.NpcEditorScreen;
import mchorse.mappet.client.gui.QuestsScreen;
import mchorse.mappet.client.gui.ScriptUIScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import java.util.List;

/**
 * Isolated client-only packet handlers so MappetNetwork stays safe on dedicated servers.
 */
public class MappetClientHandlers {
    public static void openDashboard(CompoundTag states, CompoundTag triggers) {
        Minecraft.getInstance().setScreen(new MappetDashboardScreen(states, triggers));
    }

    public static void receiveContentList(String tab, List<String> list) {
        if (Minecraft.getInstance().screen instanceof MappetDashboardScreen screen) {
            screen.receiveContentList(tab, list);
        }
    }

    public static void receiveContentData(String tab, String id, String content) {
        if (Minecraft.getInstance().screen instanceof MappetDashboardScreen screen) {
            screen.receiveContentData(tab, id, content);
        }
    }

    public static void receiveMapLog(CompoundTag tag) {
        if (Minecraft.getInstance().screen instanceof MappetDashboardScreen screen) screen.receiveMapLog(tag);
    }

    public static void openBlockEditor(BlockEditorNetwork.Open packet) {
        var client = Minecraft.getInstance();
        var parent = client.screen instanceof MappetDashboardScreen ? client.screen : null;
        client.setScreen(switch (packet.kind()) {
            case "trigger", "emitter" -> new TriggerEmitterScreen(packet, parent);
            default -> new BlockEditorScreen(packet, parent);
        });
    }

    public static void openNpcEditor(int entityId, CompoundTag stateTag) {
        Minecraft.getInstance().setScreen(new NpcEditorScreen(entityId, stateTag));
    }

    public static void openDialogue(int page, String speaker, String text, int color, boolean closable, List<String> replies) {
        Minecraft.getInstance().setScreen(new DialogueScreen(page, speaker, text, color, closable, replies));
    }

    public static void closeDialogue(int page) {
        var client = Minecraft.getInstance();
        if (client.screen instanceof DialogueScreen dialogue && dialogue.page() == page) client.setScreen(null);
    }

    public static void openScriptUI(CompoundTag uiTag) {
        UI ui = new UI();
        ui.deserializeNBT(uiTag);
        Minecraft.getInstance().setScreen(new ScriptUIScreen(ui));
    }

    public static void openQuests(CompoundTag questsTag) {
        Minecraft.getInstance().setScreen(new QuestsScreen(questsTag));
    }

    public static void openCrafting(String tableId, CompoundTag tableTag) {
        Minecraft.getInstance().setScreen(new CraftingScreen(tableId, tableTag));
    }

    public static void receiveModelSelection(MappetNetwork.ModelSelectionPayload payload) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.dimension().location().equals(payload.dimension()) && level.hasChunkAt(payload.pos())
                && level.getBlockEntity(payload.pos()) instanceof mchorse.mappet.tile.ConditionModelBlockEntity model) {
            model.setClientVariant(payload.selected());
        }
    }

    public static void receiveHudScene(MappetNetwork.HudScenePayload payload) {
        ClientHudScenes.receive(payload.action(), payload.id(), payload.index(), payload.data());
    }

    public static void updateHud(boolean remove, String id, String text, int x, int y, int color, int background) {
        if (remove) {
            ClientHudOverlay.remove(id);
        } else {
            ClientHudOverlay.set(id, text, x, y, color, background);
        }
    }

    public static void closeScreen() {
        Minecraft.getInstance().setScreen(null);
    }
}

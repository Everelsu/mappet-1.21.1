package mchorse.mappet.client;

import mchorse.mappet.api.ui.UI;
import mchorse.mappet.client.gui.ClientHudOverlay;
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
    public static void openDashboard(List<String> scripts, CompoundTag states) {
        Minecraft.getInstance().setScreen(new MappetDashboardScreen(scripts, states));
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

    public static void openNpcEditor(int entityId, CompoundTag stateTag) {
        Minecraft.getInstance().setScreen(new NpcEditorScreen(entityId, stateTag));
    }

    public static void openDialogue(String speaker, String text, int color, boolean closable, List<String> replies) {
        Minecraft.getInstance().setScreen(new DialogueScreen(speaker, text, color, closable, replies));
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

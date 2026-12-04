package mchorse.mappet.client;

import mchorse.mappet.api.ui.UI;
import mchorse.mappet.client.gui.DialogueScreen;
import mchorse.mappet.client.gui.MappetDashboardScreen;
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

    public static void receiveScriptContent(String scriptId, String code) {
        if (Minecraft.getInstance().screen instanceof MappetDashboardScreen screen) {
            screen.receiveScriptContent(scriptId, code);
        }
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

    public static void closeScreen() {
        Minecraft.getInstance().setScreen(null);
    }
}

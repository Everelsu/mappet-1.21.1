package mchorse.mappet.client;

import mchorse.mappet.client.gui.MappetDashboardScreen;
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
}

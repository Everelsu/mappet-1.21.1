package mchorse.mappet.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Client-side script HUD overlay manager rendered during RenderGuiEvent.Post.
 */
public class ClientHudOverlay {
    private static final Map<String, HudEntry> ENTRIES = new LinkedHashMap<>();

    public static void set(String id, String text, int x, int y, int color, int background) {
        ENTRIES.put(id, new HudEntry(id, text, x, y, color, background));
    }

    public static void remove(String id) {
        if ("*".equals(id)) {
            ENTRIES.clear();
        } else {
            ENTRIES.remove(id);
        }
    }

    public static void clear() {
        ENTRIES.clear();
    }

    public static void render(GuiGraphics graphics) {
        if (ENTRIES.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.font == null) {
            return;
        }
        for (HudEntry entry : ENTRIES.values()) {
            if (entry.background != 0) {
                int w = mc.font.width(entry.text) + 8;
                graphics.fill(entry.x - 4, entry.y - 3, entry.x - 4 + w, entry.y + 11, entry.background);
            }
            graphics.drawString(mc.font, entry.text, entry.x, entry.y, entry.color);
        }
    }

    public record HudEntry(String id, String text, int x, int y, int color, int background) {}
}

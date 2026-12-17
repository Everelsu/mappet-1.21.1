package mchorse.mappet.client.gui.framework;

import mchorse.mappet.Mappet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * Icon helper backed by BBS 2's MIT-licensed 16x16 icons.png atlas (256x256 texture).
 */
public class UIIcons {
    public static final ResourceLocation ATLAS = Mappet.id("textures/gui/bbs_icons.png");
    public static final int ATLAS_SIZE = 256;

    public record Icon(int u, int v) {
        public void render(GuiGraphics graphics, int x, int y) {
            graphics.blit(ATLAS, x, y, this.u, this.v, 16, 16, ATLAS_SIZE, ATLAS_SIZE);
        }
    }

    public static final Icon GEAR = new Icon(0, 0);
    public static final Icon MORE = new Icon(16, 0);
    public static final Icon SAVE = new Icon(32, 0);
    public static final Icon ADD = new Icon(48, 0);
    public static final Icon REMOVE = new Icon(64, 0);
    public static final Icon COPY = new Icon(80, 0);
    public static final Icon PASTE = new Icon(96, 0);
    public static final Icon FOLDER = new Icon(112, 0);
    public static final Icon FILE = new Icon(128, 0);
    public static final Icon PLAY = new Icon(144, 0);
    public static final Icon STOP = new Icon(160, 0);
    public static final Icon SEARCH = new Icon(176, 0);
    public static final Icon REFRESH = new Icon(192, 0);
    public static final Icon CLOSE = new Icon(208, 0);
    public static final Icon EDIT = new Icon(224, 0);
    public static final Icon USER = new Icon(240, 0);
}

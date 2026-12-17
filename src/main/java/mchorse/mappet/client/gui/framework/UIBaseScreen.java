package mchorse.mappet.client.gui.framework;

import mchorse.mappet.client.gui.MappetScreen;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * NeoForge 1.21.1 Screen host for a BBS/Mappet UIElement tree.
 */
public abstract class UIBaseScreen extends MappetScreen {
    protected final UIContext uiContext = new UIContext();
    protected final UIElement root = new UIElement();

    protected UIBaseScreen(Component title) {
        super(title);
    }

    @Override
    protected void init() {
        super.init();
        this.root.clearChildren();
        this.root.bounds(0, 0, this.width, this.height);
        this.uiContext.setFocused(null);
        this.uiContext.closeContextMenu();
        this.buildUI();
    }

    protected abstract void buildUI();

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.uiContext.graphics = graphics;
        this.uiContext.mouseX = mouseX;
        this.uiContext.mouseY = mouseY;
        this.uiContext.partialTick = partialTick;
        this.uiContext.pendingTooltip = null;

        this.renderBackdrop(graphics);
        this.root.render(this.uiContext);

        if (this.uiContext.contextMenu != null) {
            this.uiContext.contextMenu.render(this.uiContext);
        }

        this.uiContext.renderTooltip();
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    protected void renderBackdrop(GuiGraphics graphics) {
        graphics.fill(0, 0, this.width, this.height, UITheme.BG_BACKDROP);
    }

    @Override public void renderBackground(GuiGraphics graphics, int x, int y, float tick) {}

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        this.uiContext.mouseX = (int) mouseX;
        this.uiContext.mouseY = (int) mouseY;
        if (this.uiContext.contextMenu != null) {
            var menu = this.uiContext.contextMenu;
            this.uiContext.closeContextMenu();
            if (menu.mouseClicked(this.uiContext, mouseX, mouseY, button)) return true;
        }
        if (this.root.mouseClicked(this.uiContext, mouseX, mouseY, button)) {
            return true;
        }
        this.uiContext.setFocused(null);
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (this.root.mouseReleased(this.uiContext, mouseX, mouseY, button)) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (this.root.mouseDragged(this.uiContext, mouseX, mouseY, button, dragX, dragY)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        this.uiContext.mouseX = (int) mouseX;
        this.uiContext.mouseY = (int) mouseY;
        if (this.root.mouseScrolled(this.uiContext, mouseX, mouseY, scrollX, scrollY)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && this.uiContext.contextMenu != null) {
            this.uiContext.closeContextMenu();
            return true;
        }
        if (this.uiContext.focused != null && this.uiContext.focused.keyPressed(this.uiContext, keyCode, scanCode, modifiers)) {
            return true;
        }
        if (this.root.keyPressed(this.uiContext, keyCode, scanCode, modifiers)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (this.uiContext.focused != null && this.uiContext.focused.charTyped(this.uiContext, codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

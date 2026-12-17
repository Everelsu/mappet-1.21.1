package mchorse.mappet.client.gui;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.components.EditBox;
import org.lwjgl.glfw.GLFW;

/** A dashboard pane. Modal editors return to its host screen. */
abstract class DashboardEditor extends MappetScreen {
    private final Screen parent;

    DashboardEditor(Screen parent, Component title) {
        super(title);
        this.parent = parent;
    }

    final Screen editorParent() { return this.parent; }
    abstract void commit();
    boolean hasMenu() { return false; }
    boolean textFocused() { return this.getFocused() instanceof EditBox; }

    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        return key != GLFW.GLFW_KEY_ESCAPE && super.keyPressed(key, scanCode, modifiers);
    }

    @Override public void onClose() { this.minecraft.setScreen(this.parent); }
    @Override public boolean isPauseScreen() { return false; }
}

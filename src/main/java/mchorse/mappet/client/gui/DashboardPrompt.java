package mchorse.mappet.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.function.Consumer;
import java.util.function.Predicate;

final class DashboardPrompt extends MappetScreen {
    private final Screen parent;
    private final String initial;
    private final Predicate<String> valid;
    private final Consumer<String> callback;
    private EditBox input;
    private Button submit;

    DashboardPrompt(Screen parent, Component title, String initial, Predicate<String> valid, Consumer<String> callback) {
        super(title);
        this.parent = parent;
        this.initial = initial;
        this.valid = valid;
        this.callback = callback;
    }

    @Override
    protected void init() {
        String value = this.input == null ? this.initial : this.input.getValue();
        int x = this.width / 2 - 100;
        int y = this.height / 2;
        this.input = this.addRenderableWidget(new DashboardEditBox(this.font, x, y - 10, 200, 20, this.title));
        this.input.setMaxLength(512);
        this.input.setValue(value);
        this.submit = this.addRenderableWidget(DashboardButton.create(Component.translatable("gui.done"), b -> this.submit())
                .bounds(x, y + 16, 97, 20));
        this.addRenderableWidget(DashboardButton.create(Component.translatable("gui.cancel"), b -> this.onClose())
                .bounds(x + 103, y + 16, 97, 20));
        this.submit.active = this.valid.test(value.trim());
        this.input.setResponder(text -> this.submit.active = this.valid.test(text.trim()));
        this.setInitialFocus(this.input);
    }

    private void submit() {
        if (!this.submit.active) return;
        String value = this.input.getValue().trim();
        this.onClose();
        this.callback.accept(value);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            this.submit();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0x99000000);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 28, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

package mchorse.mappet.client.gui;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import mchorse.mappet.api.huds.HudScene;
import mchorse.mappet.api.huds.HudScene.Layer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;

final class HudSceneScreen extends DashboardEditor {
    private static final String KEY = "mappet.gui.huds.";
    private static final int ROW = 20;
    private final HudScene scene;
    private final Consumer<HudScene> save;
    private final DashboardContextMenu menu = new DashboardContextMenu();
    private final List<Label> labels = new ArrayList<>();
    private int selected = -1;
    private boolean morphs;
    private int scroll;
    private int dragging = -1;
    private int overlayX, overlayY, overlayWidth, overlayHeight;

    HudSceneScreen(Screen parent, String id, HudScene scene, Consumer<HudScene> save) {
        super(parent, Component.translatable("mappet.hud_editor.title", id));
        this.scene = scene;
        this.save = save;
        if (!scene.layers.isEmpty()) this.selected = 0;
    }

    @Override void commit() { this.save.accept(this.scene); }
    @Override boolean hasMenu() { return this.morphs || this.menu.isOpen(); }

    void preview(GuiGraphics graphics) {
        ClientHudScenes.renderScene(graphics, this.scene, 0, 0, 0, graphics.guiWidth(), graphics.guiHeight());
    }

    @Override protected void init() {
        this.labels.clear();
        this.addRenderableWidget(new DashboardIcon(0, 0, DashboardIcon.ATLAS, 16, 0,
                Component.translatable(KEY + "overlay.title"), this.morphs, button -> this.toggleList()));
        if (this.selected >= 0) {
            Layer layer = this.scene.layers.get(this.selected);
            int column = Math.min(115, this.width - 12);
            int base = Math.max(26, this.height - 185);
            this.addRenderableWidget(new DashboardButton(10, base, column, 18,
                    Component.literal(this.name(layer)), () -> this.openMorph(layer)));
            this.toggle(10, base + 21, column, KEY + "ortho", layer.ortho, value -> layer.ortho = value);
            int half = (column - 4) / 2;
            this.number(10, base + 48, half, "mappet.hud_editor.anchor_x", layer.anchorX,
                    value -> layer.anchorX = (float) Math.clamp(value, 0, 1));
            this.number(14 + half, base + 48, half, "mappet.hud_editor.anchor_y", layer.anchorY,
                    value -> layer.anchorY = (float) Math.clamp(value, 0, 1));
            this.number(10, base + 78, column, KEY + "expire", layer.expire,
                    value -> layer.expire = (int) Math.clamp(value, 0, Integer.MAX_VALUE));
            this.number(10, base + 110, column, KEY + "fov", this.scene.fov,
                    value -> this.scene.fov = (float) Math.clamp(value, 5, 170));
            this.toggle(10, base + 130, column, KEY + "hide", this.scene.hide, value -> this.scene.hide = value);
            this.toggle(10, base + 150, column, KEY + "global", this.scene.global, value -> this.scene.global = value);

            int x = Math.max(column + 16, (this.width - 190) / 2);
            int transformWidth = Math.min(190, this.width - x - 5);
            if (transformWidth >= 48) {
                this.vector(x, this.height - 75, transformWidth, "mappet.hud_editor.translate", layer.translate);
                this.vector(x, this.height - 75, transformWidth, "mappet.hud_editor.scale", layer.scale, 1);
                this.vector(x, this.height - 75, transformWidth, "mappet.hud_editor.rotate", layer.rotate, 2);
            }
        }
        this.overlayWidth = Math.min(this.width - 16, Math.max(140, this.width * 2 / 3));
        this.overlayHeight = this.height * 3 / 5;
        this.overlayX = (this.width - this.overlayWidth) / 2;
        this.overlayY = (this.height - this.overlayHeight) / 2;
        this.clampScroll();
    }

    private void vector(int x, int y, int width, String key, float[] vector) {
        this.vector(x, y, width, key, vector, 0);
    }

    private void vector(int x, int y, int width, String key, float[] vector, int col) {
        int step = width / 3;
        for (int axis = 0; axis < 3; axis++) {
            int index = axis;
            this.number(x + col * step, y + axis * 21, step - 4, axis == 0 ? key : "", vector[index],
                    value -> vector[index] = (float) Math.clamp(value, -10000, 10000));
        }
    }

    private void openMorph(Layer layer) {
        var actions = List.of(
                new DashboardContextMenu.Action(112, 0, "mappet.hud_editor.entity", () -> this.minecraft.setScreen(
                        new EntityPickerScreen(this.editorParent(), layer.entityId(), true, true, value -> {
                                    if (value.isBlank()) layer.morph = new CompoundTag();
                                    else {
                                        if (!value.equals(layer.entityId())) layer.morph.remove("EntityNbt");
                                        layer.morph.putString("Type", "ENTITY");
                                        layer.morph.putString("EntityId", value);
                                    }
                                    ClientHudScenes.invalidate(layer);
                                }))),
                new DashboardContextMenu.Action(80, 16, "mappet.hud_editor.text", () -> this.minecraft.setScreen(
                        new DashboardPrompt(this.editorParent(), Component.translatable("mappet.hud_editor.text"),
                                layer.text, value -> true, value -> {
                                    layer.text = value;
                                    this.rebuild();
                                }))));
        this.menu.open(this.font, 10, Math.max(25, this.height - 185), this.width, this.height, actions);
    }

    private String name(Layer layer) {
        if (!layer.text.isBlank()) return layer.text;
        if (!layer.entityId().isBlank()) return layer.entityId();
        if (layer.morph.contains("Name")) return layer.morph.getString("Name");
        return "-";
    }

    private void toggleList() {
        this.morphs = !this.morphs;
        this.menu.close();
        this.setFocused(null);
        this.dragging = -1;
        this.rebuild();
    }

    private void listContext(int x, int y) {
        var actions = new ArrayList<DashboardContextMenu.Action>();
        actions.add(new DashboardContextMenu.Action(64, 0, KEY + "context.add", () -> {
            this.scene.layers.add(new Layer(new CompoundTag()));
            this.selected = this.scene.layers.size() - 1;
            this.scroll = Math.max(0, this.selected - this.visibleRows() + 1);
            this.rebuild();
        }));
        if (this.selected >= 0) {
            actions.add(new DashboardContextMenu.Action(192, 0, KEY + "context.copy", () -> {
                CompoundTag tag = this.scene.layers.get(this.selected).write();
                tag.putBoolean("_HUDMorphCopy", true);
                this.minecraft.keyboardHandler.setClipboard(tag.toString());
            }));
            try {
                CompoundTag pasted = TagParser.parseTag(this.minecraft.keyboardHandler.getClipboard());
                if (pasted.getBoolean("_HUDMorphCopy")) {
                    pasted.remove("_HUDMorphCopy");
                    actions.add(new DashboardContextMenu.Action(208, 0, KEY + "context.paste", () -> {
                        this.scene.layers.add(new Layer(pasted));
                        this.selected = this.scene.layers.size() - 1;
                        this.scroll = Math.max(0, this.selected - this.visibleRows() + 1);
                        this.rebuild();
                    }));
                }
            } catch (CommandSyntaxException ignored) {
                // Clipboard does not contain a copied HUD morph.
            }
            actions.add(new DashboardContextMenu.Action(96, 0, KEY + "context.remove", () -> {
                this.scene.layers.remove(this.selected);
                this.selected = Math.min(Math.max(0, this.selected - 1), this.scene.layers.size() - 1);
                this.rebuild();
            }));
        }
        this.menu.open(this.font, x, y, this.width, this.height, actions);
    }

    private int listIndex(double x, double y) {
        if (x < this.overlayX || x >= this.overlayX + this.overlayWidth || y < this.overlayY + ROW
                || y >= this.overlayY + this.overlayHeight) return -1;
        return this.scroll + (int) (y - this.overlayY - ROW) / ROW;
    }

    private int visibleRows() { return Math.max(1, (this.overlayHeight - ROW) / ROW); }
    private void clampScroll() { this.scroll = Math.clamp(this.scroll, 0, Math.max(0, this.scene.layers.size() - this.visibleRows())); }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (this.menu.click(x, y, button)) return true;
        if (!this.morphs) return super.mouseClicked(x, y, button);
        int index = this.listIndex(x, y);
        if (index >= 0 && index < this.scene.layers.size()) {
            this.selected = index;
            if (button == 0) this.dragging = index;
            this.rebuild();
        }
        if (button == 1 && index >= 0) this.listContext((int) x, (int) y);
        if (button == 0 && index < 0 && (x < this.overlayX || x >= this.overlayX + this.overlayWidth
                || y < this.overlayY || y >= this.overlayY + this.overlayHeight)) this.toggleList();
        return true;
    }

    @Override public boolean mouseReleased(double x, double y, int button) {
        if (this.dragging < 0 || !this.morphs) return super.mouseReleased(x, y, button);
        int index = this.listIndex(x, y);
        if (index >= 0 && index < this.scene.layers.size() && index != this.dragging) {
            Layer layer = this.scene.layers.remove(this.dragging);
            this.scene.layers.add(index, layer);
            this.selected = index;
            this.rebuild();
        }
        this.dragging = -1;
        return true;
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (!this.morphs) return super.mouseScrolled(x, y, horizontal, vertical);
        this.scroll += vertical > 0 ? -1 : vertical < 0 ? 1 : 0;
        this.clampScroll();
        return true;
    }

    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (this.menu.isOpen()) {
                this.menu.close();
                return true;
            }
            if (this.morphs) {
                this.toggleList();
                return true;
            }
        }
        return super.keyPressed(key, scan, modifiers);
    }

    private void toggle(int x, int y, int w, String key, boolean value, Consumer<Boolean> change) {
        this.addRenderableWidget(new DashboardToggle(x, y, w, 18,
                Component.translatable(key), value, change));
    }

    private void number(int x, int y, int w, String key, double initial, DoubleConsumer change) {
        Component label = key.isEmpty() ? Component.empty() : Component.translatable(key);
        if (!key.isEmpty()) this.labels.add(new Label(x, y - 10, w, label));
        EditBox input = new DashboardEditBox(this.font, x, y, w, 18, label);
        input.setMaxLength(30);
        input.setValue(initial == Math.rint(initial) ? Long.toString((long) initial) : Float.toString((float) initial));
        input.setResponder(raw -> {
            try {
                double value = Double.parseDouble(raw);
                if (Double.isFinite(value)) change.accept(value);
            } catch (NumberFormatException ignored) {
                // Incomplete numbers leave the last valid value in the preview.
            }
        });
        this.addRenderableWidget(input);
    }

    private void rebuild() {
        this.setFocused(null);
        this.clearWidgets();
        this.init();
    }

    @Override public void renderBackground(GuiGraphics graphics, int x, int y, float tick) {
        for (Label label : this.labels) {
            graphics.drawString(this.font, this.font.plainSubstrByWidth(label.title.getString(), label.width),
                    label.x, label.y, 0xFFFFFF);
        }
        if (this.selected >= 0) {
            String name = this.font.plainSubstrByWidth(this.name(this.scene.layers.get(this.selected)), this.width - 28);
            graphics.fill(21, 4, 27 + this.font.width(name), 16, 0x80000000);
            graphics.drawString(this.font, name, 23, 6, 0xFFFFFF);
        }
    }

    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
        super.render(graphics, mouseX, mouseY, tick);
        if (this.morphs) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 100);
            graphics.fill(this.overlayX, this.overlayY, this.overlayX + this.overlayWidth,
                    this.overlayY + this.overlayHeight, 0xEE000000);
            graphics.drawString(this.font, Component.translatable(KEY + "overlay.title"), this.overlayX + 6, this.overlayY + 6, 0xFFFFFF);
            int end = Math.min(this.scene.layers.size(), this.scroll + this.visibleRows());
            for (int i = this.scroll; i < end; i++) {
                int y = this.overlayY + ROW * (1 + i - this.scroll);
                if (i == this.selected || this.listIndex(mouseX, mouseY) == i) {
                    graphics.fill(this.overlayX, y, this.overlayX + this.overlayWidth, y + ROW,
                            i == this.selected ? 0xAA0088FF : 0x55FFFFFF);
                }
                graphics.blit(DashboardIcon.ATLAS, this.overlayX + 3, y + 2, 112, 0, 16, 16);
                graphics.drawString(this.font, this.font.plainSubstrByWidth(this.name(this.scene.layers.get(i)), this.overlayWidth - 28),
                        this.overlayX + 23, y + 6, 0xFFFFFF);
            }
            if (this.scene.layers.isEmpty()) {
                graphics.drawCenteredString(this.font, Component.translatable("mappet.gui.right_click"),
                        this.width / 2, this.overlayY + this.overlayHeight / 2, 0xFFFFFF);
            }
            graphics.pose().popPose();
        }
        this.menu.render(graphics, this.font, mouseX, mouseY);
    }

    private record Label(int x, int y, int width, Component title) {}
}

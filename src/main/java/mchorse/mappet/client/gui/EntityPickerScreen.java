package mchorse.mappet.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Search, category filter, and selection-following scroll adapted from the BBS FS form browser. */
public final class EntityPickerScreen extends MappetScreen {
    private static final String KEY = "mappet.entity_picker.";
    private static final String ALL = "all";
    private static final int ROW = 19;
    private final Screen parent;
    private final boolean livingOnly;
    private final boolean allowClear;
    private final Consumer<String> callback;
    private List<Entry> entities = List.of();
    private List<Entry> filtered = List.of();
    private String selectedId;
    private String query = "";
    private String category = ALL;
    private int selected = -1;
    private int scroll;
    private int left, right, listRight, top, bottom;
    private EditBox search;
    private DashboardButton done;
    private Entity preview;
    private EntityType<?> previewType;

    public EntityPickerScreen(Screen parent, String initial, boolean livingOnly, boolean allowClear, Consumer<String> callback) {
        super(Component.translatable("mappet.editor.entity"));
        this.parent = parent;
        this.selectedId = initial;
        this.livingOnly = livingOnly;
        this.allowClear = allowClear;
        this.callback = callback;
    }

    @Override protected void init() {
        this.left = Math.max(12, (this.width - 470) / 2);
        this.right = this.width - this.left;
        this.listRight = this.left + (this.right - this.left) * 55 / 100;
        this.top = 53;
        this.bottom = this.height - 34;
        this.entities = BuiltInRegistries.ENTITY_TYPE.entrySet().stream()
                .filter(row -> row.getValue() != EntityType.PLAYER)
                .map(row -> new Entry(row.getKey().location(), row.getValue()))
                .sorted(Comparator.comparing((Entry entry) -> entry.type.getDescription().getString(),
                        String.CASE_INSENSITIVE_ORDER).thenComparing(entry -> entry.id.toString()))
                .toList();

        int categoryWidth = Math.min(115, (this.right - this.left) / 3);
        var categories = new java.util.ArrayList<String>();
        categories.add(ALL);
        this.entities.stream().map(entry -> entry.type.getCategory().getName()).distinct().sorted().forEach(categories::add);
        this.addRenderableWidget(DashboardCycle.<String>builder(value -> Component.translatable(KEY + "category." + value))
                .withValues(categories).withInitialValue(this.category).displayOnlyValue()
                .create(this.left, 29, categoryWidth, 20, Component.translatable(KEY + "category"), (button, value) -> {
                    this.category = value;
                    this.filter();
                }));
        this.search = this.addRenderableWidget(new DashboardEditBox(this.font, this.left + categoryWidth + 5, 29,
                this.right - this.left - categoryWidth - 5, 20, Component.translatable("mappet.gui.search")));
        this.search.setHint(Component.translatable("mappet.gui.search"));
        this.search.setMaxLength(120);
        this.search.setValue(this.query);
        this.search.setResponder(value -> { this.query = value; this.filter(); });

        int center = (this.left + this.right) / 2;
        int width = Math.min(90, (this.right - this.left - 10) / (this.allowClear ? 3 : 2));
        int buttonX = center - (this.allowClear ? width + width / 2 + 5 : width + 2);
        this.done = this.addRenderableWidget(new DashboardButton(buttonX, this.height - 28, width, 20,
                Component.translatable("gui.done"), this::acceptSelected));
        if (this.allowClear) {
            buttonX += width + 5;
            this.addRenderableWidget(new DashboardButton(buttonX, this.height - 28, width, 20,
                    Component.translatable(KEY + "clear"), () -> this.accept("")));
        }
        this.addRenderableWidget(new DashboardButton(buttonX + width + 5, this.height - 28, width, 20,
                Component.translatable("gui.cancel"), this::onClose));
        this.filter();
        this.setInitialFocus(this.search);
    }

    private void filter() {
        String text = this.query.strip().toLowerCase(Locale.ROOT);
        this.filtered = this.entities.stream()
                .filter(entry -> this.category.equals(ALL) || entry.type.getCategory().getName().equals(this.category))
                .filter(entry -> entry.id.toString().contains(text)
                        || entry.type.getDescription().getString().toLowerCase(Locale.ROOT).contains(text))
                .sorted(Comparator.comparing(entry -> !entry.id.toString().equals(text)))
                .toList();
        this.scroll = 0;
        int current = -1;
        for (int i = 0; i < this.filtered.size(); i++) {
            String id = this.filtered.get(i).id.toString();
            if (id.equals(text)) { current = i; break; }
            if (id.equals(this.selectedId)) current = i;
        }
        this.select(current < 0 && !this.filtered.isEmpty() ? 0 : current);
    }

    private int rows() { return Math.max(1, (this.bottom - this.top) / ROW); }

    private void select(int item) {
        this.selected = item;
        if (item >= 0) {
            Entry entry = this.filtered.get(item);
            this.selectedId = entry.id.toString();
            if (this.previewType != entry.type && this.minecraft.level != null) {
                this.previewType = entry.type;
                this.preview = null;
                try {
                    this.preview = entry.type.create(this.minecraft.level);
                } catch (RuntimeException ignored) {
                    // Some modded types need spawn data. They cannot be constructed by a Mappet morph either.
                }
            }
            if (item < this.scroll) this.scroll = item;
            if (item >= this.scroll + this.rows()) this.scroll = item - this.rows() + 1;
        }
        this.done.active = item >= 0 && this.preview != null && (!this.livingOnly || this.preview instanceof LivingEntity);
    }

    private void acceptSelected() {
        if (this.done.active) this.accept(this.selectedId);
    }

    private void accept(String id) {
        this.callback.accept(id);
        this.onClose();
    }

    @Override public boolean mouseClicked(double x, double y, int button) {
        if (button == 0 && x >= this.left && x < this.listRight && y >= this.top && y < this.bottom) {
            int row = (int) (y - this.top) / ROW;
            int item = this.scroll + row;
            if (row < this.rows() && item < this.filtered.size()) this.select(item);
            return true;
        }
        return super.mouseClicked(x, y, button);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (x >= this.left && x < this.listRight && y >= this.top && y < this.bottom && vertical != 0) {
            this.scroll = Math.clamp(this.scroll + (vertical > 0 ? -1 : 1), 0, Math.max(0, this.filtered.size() - this.rows()));
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            if (this.getFocused() == this.search || this.getFocused() == null) {
                this.acceptSelected();
                return true;
            }
        }
        int offset = switch (key) {
            case GLFW.GLFW_KEY_UP -> -1;
            case GLFW.GLFW_KEY_DOWN -> 1;
            case GLFW.GLFW_KEY_PAGE_UP -> -this.rows();
            case GLFW.GLFW_KEY_PAGE_DOWN -> this.rows();
            default -> 0;
        };
        if (offset != 0 && !this.filtered.isEmpty()) {
            this.select(Math.clamp(this.selected + offset, 0, this.filtered.size() - 1));
            return true;
        }
        if (key == GLFW.GLFW_KEY_F && hasControlDown()) {
            this.setFocused(this.search);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
        graphics.fill(0, 0, this.width, this.height, 0xC0101010);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 13, 0xFFFFFF);
        graphics.fill(this.left, this.top, this.listRight, this.bottom, 0xAA000000);
        graphics.fill(this.listRight + 5, this.top, this.right, this.bottom, 0xAA000000);
        for (int i = this.scroll; i < Math.min(this.filtered.size(), this.scroll + this.rows()); i++) {
            Entry entry = this.filtered.get(i);
            int y = this.top + (i - this.scroll) * ROW;
            if (i == this.selected || mouseX >= this.left && mouseX < this.listRight && mouseY >= y && mouseY < y + ROW) {
                graphics.fill(this.left, y, this.listRight, y + ROW, i == this.selected ? 0xAA0088FF : 0x440088FF);
            }
            graphics.drawString(this.font, this.font.plainSubstrByWidth(entry.type.getDescription().getString(),
                    this.listRight - this.left - 12), this.left + 5, y + 6, 0xFFFFFF);
        }
        if (this.filtered.isEmpty()) {
            graphics.drawCenteredString(this.font, Component.translatable(KEY + "empty"), (this.left + this.listRight) / 2,
                    (this.top + this.bottom) / 2, 0xFFFFFF);
        }
        if (this.selected < 0) return;
        int center = (this.listRight + 5 + this.right) / 2;
        int caption = this.bottom - 13;
        if (this.preview instanceof LivingEntity living && caption - this.top > 24) {
            int amount = Math.max(1, Math.min(this.right - this.listRight - 15, caption - this.top - 17));
            float scale = Math.min(75, amount * 0.8F / Math.max(0.65F, Math.max(living.getBbHeight(), living.getBbWidth())));
            graphics.enableScissor(this.listRight + 5, this.top, this.right, caption - 3);
            try {
                var rotation = new Quaternionf().rotateZ((float) Math.PI).rotateY((float) Math.PI - 0.38F);
                InventoryScreen.renderEntityInInventory(graphics, center, caption - 8, scale, new Vector3f(), rotation, null, living);
            } finally {
                graphics.disableScissor();
            }
        } else {
            String key = this.preview == null || this.livingOnly ? "unavailable" : "no_preview";
            var lines = this.font.split(Component.translatable(KEY + key), Math.max(25, this.right - this.listRight - 12));
            int y = (caption + this.top - lines.size() * 10) / 2;
            for (var line : lines) {
                graphics.drawCenteredString(this.font, line, center, y, 0xBBBBBB);
                y += 10;
            }
        }
        graphics.drawCenteredString(this.font, this.font.plainSubstrByWidth(this.selectedId,
                this.right - this.listRight - 14), center, caption, 0xBBBBBB);
    }

    @Override public void onClose() { this.minecraft.setScreen(this.parent); }
    @Override public boolean isPauseScreen() { return false; }

    private record Entry(ResourceLocation id, EntityType<?> type) {}
}

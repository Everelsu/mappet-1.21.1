package mchorse.mappet.client.gui.editors;

import mchorse.mappet.api.crafting.CraftingRecipe;
import mchorse.mappet.api.crafting.CraftingTable;
import mchorse.mappet.client.gui.framework.UIContext;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.UITheme;
import mchorse.mappet.client.gui.framework.elements.UIButton;
import mchorse.mappet.client.gui.framework.elements.UITextbox;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.network.chat.Component;

/**
 * Visual Crafting Table editor panel embedded inside MappetDashboardScreen.
 */
public class UICraftingEditor extends UIElement {
    private final CraftingTable table = new CraftingTable();
    private final UITextbox titleBox;
    private final UITextbox actionBox;
    private final UIButton addRecipeBtn;
    private final UIButton clearRecipesBtn;

    public UICraftingEditor() {
        this.titleBox = this.add(new UITextbox("", v -> this.table.title = v).placeholder("Table Title"));
        this.actionBox = this.add(new UITextbox("Craft", v -> this.table.action = v).placeholder("Craft button label"));
        this.addRecipeBtn = this.add(new UIButton("+ Add Sample Recipe", b -> {
            CraftingRecipe r = new CraftingRecipe();
            r.title = "Recipe #" + (this.table.recipes.size() + 1);
            r.inputs.add(new CraftingRecipe.ItemEntry("minecraft:iron_ingot", 2));
            r.outputs.add(new CraftingRecipe.ItemEntry("minecraft:emerald", 1));
            this.table.recipes.add(r);
        }).color(UITheme.POSITIVE));
        this.clearRecipesBtn = this.add(new UIButton("Clear Recipes", b -> this.table.recipes.clear()).color(UITheme.NEGATIVE));
    }

    public void loadJson(String json) {
        try {
            this.table.deserializeNBT(NBTToJsonLike.parse(json));
        } catch (Exception ignored) {}
        this.titleBox.setText(this.table.title);
        this.actionBox.setText(this.table.action);
    }

    public String toJson() {
        return NBTToJsonLike.toJsonLike(this.table.serializeNBT());
    }

    private void layoutWidgets() {
        int x = this.area.x + 10;
        int w = this.area.w - 20;
        int y = this.area.y + 22;
        int half = (w - 4) / 2;
        this.titleBox.bounds(x, y, w, 18); y += 34;
        this.actionBox.bounds(x, y, w, 18); y += 24;
        this.addRecipeBtn.bounds(x, y, half, 18);
        this.clearRecipesBtn.bounds(x + half + 4, y, half, 18);
    }

    @Override
    protected void renderSelf(UIContext ctx) {
        this.layoutWidgets();
        ctx.box(this.area, UITheme.BG_PANEL);
        ctx.outline(this.area, UITheme.BORDER);
        ctx.text(Component.translatable("mappet.gui.crafting.title").getString(), this.area.x + 10, this.area.y + 10, UITheme.TEXT);
        ctx.text(Component.translatable("mappet.gui.crafting.action").getString(), this.area.x + 10, this.area.y + 44, UITheme.TEXT);

        int y = this.area.y + 108;
        ctx.text("Recipes (" + this.table.recipes.size() + "):", this.area.x + 12, y, UITheme.ACCENT_BRIGHT);
        y += 14;
        for (int i = 0; i < this.table.recipes.size() && y < this.area.ey() - 12; i++) {
            CraftingRecipe r = this.table.recipes.get(i);
            String line = (i + 1) + ". " + (r.title.isEmpty() ? "Recipe" : r.title)
                    + " [" + r.inputs.size() + " in -> " + r.outputs.size() + " out]";
            ctx.text(line, this.area.x + 16, y, UITheme.TEXT);
            y += 12;
        }
    }
}

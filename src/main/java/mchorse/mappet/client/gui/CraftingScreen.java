package mchorse.mappet.client.gui;

import mchorse.mappet.api.crafting.CraftingRecipe;
import mchorse.mappet.api.crafting.CraftingTable;
import mchorse.mappet.network.MappetNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Interactive Mappet Crafting Table screen.
 */
public class CraftingScreen extends MappetScreen {
    private final String tableId;
    private final CraftingTable table = new CraftingTable();
    private int selectedIndex = 0;

    public CraftingScreen(String tableId, CompoundTag tag) {
        super(Component.literal(tableId));
        this.tableId = tableId;
        if (tag != null) {
            this.table.deserializeNBT(tag);
        }
    }

    @Override
    protected void init() {
        this.clearWidgets();
        int y = 40;
        for (int i = 0; i < this.table.recipes.size(); i++) {
            final int idx = i;
            CraftingRecipe r = this.table.recipes.get(i);
            String label = r.title.isEmpty() ? ("Recipe #" + (i + 1)) : r.title;
            this.addRenderableWidget(DashboardButton.create(Component.literal(label), b -> this.selectedIndex = idx)
                    .bounds(14, y, 150, 20));
            y += 22;
        }

        if (!this.table.recipes.isEmpty()) {
            this.addRenderableWidget(DashboardButton.create(Component.literal(this.table.action), b -> {
                PacketDistributor.sendToServer(new MappetNetwork.CraftRecipePayload(this.tableId, this.selectedIndex));
            }).bounds(180, this.height - 34, 120, 20));
        }

        this.addRenderableWidget(DashboardButton.create(Component.literal("Close"), b -> this.onClose())
                .bounds(this.width - 70, 10, 56, 20));
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(0, 0, this.width, 34, 0xCC111118);
        String header = this.table.title.isEmpty() ? ("Crafting: " + this.tableId) : this.table.title;
        graphics.drawString(this.font, header, 14, 13, 0x33CC88);

        if (this.selectedIndex >= 0 && this.selectedIndex < this.table.recipes.size()) {
            CraftingRecipe r = this.table.recipes.get(this.selectedIndex);
            int x = 180;
            int y = 46;
            graphics.drawString(this.font, r.title.isEmpty() ? "Recipe" : r.title, x, y, 0xFFFFFF);
            y += 16;
            if (!r.description.isEmpty()) {
                graphics.drawString(this.font, r.description, x, y, 0xCCCCCC);
                y += 16;
            }
            graphics.drawString(this.font, "Inputs:", x, y, 0xFFAA44);
            y += 12;
            for (CraftingRecipe.ItemEntry in : r.inputs) {
                graphics.drawString(this.font, "  - " + in.itemId() + " x" + in.count(), x, y, 0xDDDDDD);
                y += 11;
            }
            y += 6;
            graphics.drawString(this.font, "Outputs:", x, y, 0x44FF88);
            y += 12;
            for (CraftingRecipe.ItemEntry out : r.outputs) {
                graphics.drawString(this.font, "  - " + out.itemId() + " x" + out.count(), x, y, 0xDDDDDD);
                y += 11;
            }
        }

    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

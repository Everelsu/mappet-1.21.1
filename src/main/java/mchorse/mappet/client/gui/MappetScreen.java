package mchorse.mappet.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Common world dimming and McLib-style tooltips, scoped to Mappet screens. */
public abstract class MappetScreen extends Screen {
    private List<FormattedCharSequence> tooltip = List.of();
    private ClientTooltipPositioner positioner;

    protected MappetScreen(Component title) { super(title); }

    @Override public void renderBackground(GuiGraphics graphics, int x, int y, float tick) {
        graphics.fillGradient(0, 0, this.width, this.height, 0xC0101010, 0xD0101010);
    }

    @Override protected void clearTooltipForNextRenderPass() {
        super.clearTooltipForNextRenderPass();
        this.tooltip = List.of();
        this.positioner = null;
    }

    @Override public void setTooltipForNextRenderPass(List<FormattedCharSequence> lines,
                                                      ClientTooltipPositioner positioner, boolean replace) {
        if (replace || this.tooltip.isEmpty()) {
            this.tooltip = lines;
            this.positioner = positioner;
        }
    }

    public void drawTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (this.tooltip.isEmpty() || this.positioner == null) return;
        int width = this.tooltip.stream().mapToInt(this.font::width).max().orElse(0);
        int height = this.tooltip.size() * 10;
        var position = this.positioner.positionTooltip(this.width, this.height, mouseX, mouseY, width, height);
        int x = Math.clamp(position.x(), 4, Math.max(4, this.width - width - 4));
        int y = Math.clamp(position.y(), 4, Math.max(4, this.height - height - 4));
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);
        for (int i = 6; i > 0; i--) {
            graphics.renderOutline(x - 4 - i, y - 4 - i, width + 8 + i * 2, height + 8 + i * 2,
                    (7 - i) * 0x09000000 | 0x0088FF);
        }
        graphics.fill(x - 4, y - 4, x + width + 4, y + height + 4, 0xFF000000);
        for (var line : this.tooltip) {
            graphics.drawString(this.font, line, x, y, 0xFFFFFF, false);
            y += 10;
        }
        graphics.pose().popPose();
        this.clearTooltipForNextRenderPass();
    }
}

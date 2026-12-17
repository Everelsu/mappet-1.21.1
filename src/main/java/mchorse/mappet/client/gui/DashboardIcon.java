package mchorse.mappet.client.gui;

import mchorse.mappet.Mappet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

final class DashboardIcon extends Button {
    static final ResourceLocation ATLAS = Mappet.id("textures/gui/dashboard.png");
    static final ResourceLocation METAMORPH_ATLAS = Mappet.id("textures/gui/metamorph_dashboard.png");
    static final ResourceLocation MAPPET_ATLAS = Mappet.id("textures/gui/icons.png");

    private final ResourceLocation texture;
    private final int u;
    private final int v;
    private final boolean selected;

    DashboardIcon(int x, int y, ResourceLocation texture, int u, int v, Component label, boolean selected, OnPress action) {
        super(x, y, 20, 20, label, action, DEFAULT_NARRATION);
        this.texture = texture;
        this.u = u;
        this.v = v;
        this.selected = selected;
        this.setTooltip(Tooltip.create(label));
    }

    static Button row(int x, int y, int width, Component label, boolean selected, OnPress action) {
        return new Button(x, y, width, 18, label, action, DEFAULT_NARRATION) {
            @Override
            protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(),
                        selected ? 0xAA0088FF : this.isHoveredOrFocused() ? 0x66FFFFFF : 0x33000000);
                graphics.drawString(Minecraft.getInstance().font, this.getMessage(), this.getX() + 4, this.getY() + 5, 0xFFFFFF);
            }
        };
    }

    static Button file(int x, int y, int width, Component label, int u, int v, boolean selected, OnPress action) {
        return new Button(x, y, width, 20, label, action, DEFAULT_NARRATION) {
            @Override protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float tick) {
                if (selected || this.isHoveredOrFocused()) {
                    graphics.fill(this.getX(), this.getY(), this.getRight(), this.getBottom(),
                            selected ? 0xAA0088FF : 0x440088FF);
                }
                graphics.blit(ATLAS, this.getX() + 2, this.getY() + 2, u, v, 16, 16);
                graphics.drawString(Minecraft.getInstance().font, this.getMessage(), this.getX() + 22, this.getY() + 6, 0xFFFFFF);
            }
        };
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (this.selected) {
            graphics.fill(this.getX(), this.getY(), this.getX() + 20, this.getY() + 20,
                    0xAA0088FF);
        }
        float shade = !this.active ? 0.25F : this.isHoveredOrFocused() ? 0.667F : 1F;
        graphics.setColor(shade, shade, shade, this.active ? 1F : 0.5F);
        graphics.blit(this.texture, this.getX() + 2, this.getY() + 2, this.u, this.v, 16, 16);
        graphics.setColor(1, 1, 1, 1);
    }
}

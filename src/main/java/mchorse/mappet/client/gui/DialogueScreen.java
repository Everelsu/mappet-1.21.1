package mchorse.mappet.client.gui;

import mchorse.mappet.network.MappetNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * Interactive branching Dialogue screen for Mappet 1.21.1.
 */
public class DialogueScreen extends Screen {
    private final String speaker;
    private final String reactionText;
    private final int reactionColor;
    private final boolean closable;
    private final List<String> replies;

    public DialogueScreen(String speaker, String reactionText, int reactionColor, boolean closable, List<String> replies) {
        super(Component.literal(speaker));
        this.speaker = speaker;
        this.reactionText = reactionText;
        this.reactionColor = reactionColor;
        this.closable = closable;
        this.replies = replies;
    }

    @Override
    protected void init() {
        this.clearWidgets();
        int boxWidth = Math.min(420, this.width - 40);
        int x = (this.width - boxWidth) / 2;
        int startY = this.height - 34 - (Math.max(1, this.replies.size()) * 24);

        if (this.replies.isEmpty()) {
            this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> this.onClose())
                    .bounds(x, this.height - 32, boxWidth, 20).build());
        } else {
            for (int i = 0; i < this.replies.size(); i++) {
                final int idx = i;
                String text = this.replies.get(i);
                this.addRenderableWidget(Button.builder(Component.literal((i + 1) + ". " + text), b -> {
                    PacketDistributor.sendToServer(new MappetNetwork.DialogueReplyPayload(idx));
                }).bounds(x, startY + i * 24, boxWidth, 20).build());
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int boxWidth = Math.min(440, this.width - 24);
        int x = (this.width - boxWidth) / 2;
        int panelTop = this.height - 130 - (Math.max(1, this.replies.size()) * 24);
        int panelBottom = this.height - 8;

        graphics.fill(x, Math.max(16, panelTop), x + boxWidth, panelBottom, 0xCC0E0E14);
        graphics.fill(x, Math.max(16, panelTop), x + boxWidth, Math.max(16, panelTop) + 2, 0xFF0088FF);

        int textY = Math.max(24, panelTop + 10);
        graphics.drawString(this.font, this.speaker, x + 12, textY, 0xFFCC44);
        textY += 16;

        List<FormattedCharSequence> lines = this.font.split(Component.literal(this.reactionText), boxWidth - 24);
        for (FormattedCharSequence line : lines) {
            graphics.drawString(this.font, line, x + 12, textY, this.reactionColor);
            textY += 11;
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return this.closable;
    }

    @Override
    public void onClose() {
        PacketDistributor.sendToServer(new MappetNetwork.DialogueReplyPayload(-1));
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

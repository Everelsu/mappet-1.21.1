package mchorse.mappet.client.gui;

import mchorse.mappet.network.MappetNetwork;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class DialogueScreen extends MappetScreen {
    private final int page;
    private final String reactionText;
    private final int reactionColor;
    private final boolean closable;
    private final List<String> replies;
    private List<FormattedCharSequence> lines = List.of();
    private int firstReply;
    private int firstLine;
    private boolean pending;

    public DialogueScreen(int page, String speaker, String reactionText, int reactionColor, boolean closable, List<String> replies) {
        super(Component.literal(speaker));
        this.page = page;
        this.reactionText = reactionText;
        this.reactionColor = reactionColor;
        this.closable = closable;
        this.replies = List.copyOf(replies);
    }

    public int page() { return this.page; }

    @Override
    protected void init() {
        int boxWidth = Math.min(420, this.width - 40);
        int x = (this.width - boxWidth) / 2;
        this.lines = this.font.split(Component.literal(this.reactionText), boxWidth - 12);
        this.firstLine = Math.clamp(this.firstLine, 0, Math.max(0, this.lines.size() - this.visibleLines()));
        if (this.replies.isEmpty()) {
            this.addRenderableWidget(DashboardButton.create(Component.translatable("gui.done"), b -> this.onClose())
                    .bounds(x, this.height - 32, boxWidth, 20)).active = !this.pending;
            return;
        }

        int visible = this.visibleReplies();
        this.firstReply = Math.clamp(this.firstReply, 0, this.replies.size() - visible);
        for (int i = 0; i < visible; i++) {
            int index = this.firstReply + i;
            String value = this.replies.get(index);
            Component label = value.isEmpty() ? Component.translatable("mappet.dialogue_graph.continue")
                    : Component.literal((index + 1) + ". " + value);
            Button button = DashboardButton.create(Component.literal(this.font.plainSubstrByWidth(label.getString(), boxWidth - 10)),
                    b -> this.send(index)).bounds(x, this.repliesTop() + i * 22, boxWidth, 20);
            button.setTooltip(Tooltip.create(label));
            button.active = !this.pending;
            this.addRenderableWidget(button);
        }
    }

    private int visibleReplies() { return Math.min(this.replies.size(), Math.max(1, Math.min(5, this.height / 45))); }
    private int repliesTop() { return this.height - 32 - Math.max(0, this.visibleReplies() - 1) * 22; }
    private int dialogueTop() { return Math.max(10, this.repliesTop() - 113); }
    private int visibleLines() { return Math.max(1, (this.repliesTop() - this.dialogueTop() - 29) / 11); }

    private void send(int index) {
        if (this.pending) return;
        this.pending = true;
        this.children().forEach(widget -> {
            if (widget instanceof Button button) button.active = false;
        });
        PacketDistributor.sendToServer(new MappetNetwork.DialogueReplyPayload(this.page, index));
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        if (vertical == 0) return false;
        int offset = vertical > 0 ? -1 : 1;
        if (y >= this.repliesTop() && this.replies.size() > this.visibleReplies()) {
            this.firstReply += offset;
            this.setFocused(null);
            this.clearWidgets();
            this.init();
            return true;
        }
        if (y >= this.dialogueTop() && y < this.repliesTop() && this.lines.size() > this.visibleLines()) {
            this.firstLine = Math.clamp(this.firstLine + offset, 0, this.lines.size() - this.visibleLines());
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int width = Math.min(440, this.width - 24);
        int x = (this.width - width) / 2;
        int top = this.dialogueTop();
        graphics.fill(x, top, x + width, this.height - 8, 0xD90E0E14);
        graphics.fill(x, top, x + width, top + 2, 0xFF0088FF);
        graphics.drawString(this.font, this.title, x + 12, top + 10, 0xFFCC44);
        for (int i = 0; i < this.visibleLines() && this.firstLine + i < this.lines.size(); i++) {
            graphics.drawString(this.font, this.lines.get(this.firstLine + i), x + 12,
                    top + 24 + i * 11, 0xFF000000 | this.reactionColor);
        }
        if (this.replies.size() > this.visibleReplies()) {
            String range = (this.firstReply + 1) + "–" + (this.firstReply + this.visibleReplies()) + " / " + this.replies.size();
            graphics.drawString(this.font, range, x + width - this.font.width(range) - 12, this.height - 19, 0xDDDDDD);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() { return this.closable || this.replies.isEmpty(); }

    @Override
    public void onClose() {
        if (this.shouldCloseOnEsc()) this.send(-1);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}

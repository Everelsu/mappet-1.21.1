package mchorse.mappet.client.gui;

import mchorse.mappet.api.quests.Quest;
import mchorse.mappet.api.quests.Quests;
import mchorse.mappet.api.quests.objectives.AbstractObjective;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Player Quest Journal screen (opened with 'J' keybind).
 */
public class QuestsScreen extends Screen {
    private final Quests quests = new Quests();
    private final List<Quest> list = new ArrayList<>();
    private Quest selected;

    public QuestsScreen(CompoundTag questsTag) {
        super(Component.literal("Quests"));
        if (questsTag != null) {
            this.quests.deserializeNBT(questsTag);
        }
        this.list.addAll(this.quests.quests.values());
        if (!this.list.isEmpty()) {
            this.selected = this.list.getFirst();
        }
    }

    @Override
    protected void init() {
        this.clearWidgets();
        int y = 36;
        for (Quest q : this.list) {
            if (y + 22 > this.height - 16) break;
            this.addRenderableWidget(Button.builder(Component.literal(q.getTitle()), b -> this.selected = q)
                    .bounds(14, y, 140, 20).build());
            y += 22;
        }
        this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> this.onClose())
                .bounds(this.width - 70, 10, 56, 20).build());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(0, 0, this.width, 34, 0xCC111118);
        graphics.drawString(this.font, "Mappet Quests (" + this.list.size() + ")", 14, 13, 0xFFCC44);

        if (this.selected != null) {
            int x = 170;
            int y = 44;
            graphics.drawString(this.font, this.selected.getTitle(), x, y, 0xFFFFFF);
            y += 16;
            if (!this.selected.story.isEmpty()) {
                graphics.drawString(this.font, this.selected.story, x, y, 0xCCCCCC);
                y += 18;
            }
            graphics.drawString(this.font, "Objectives:", x, y, 0x88CCFF);
            y += 14;
            for (AbstractObjective obj : this.selected.objectives) {
                graphics.drawString(this.font, "- " + obj.stringify(null), x + 6, y, 0xDDDDDD);
                y += 12;
            }
        } else {
            graphics.drawString(this.font, "No active quests.", 170, 48, 0xAAAAAA);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

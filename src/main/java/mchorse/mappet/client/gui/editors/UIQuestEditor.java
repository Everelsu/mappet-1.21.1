package mchorse.mappet.client.gui.editors;

import mchorse.mappet.api.quests.Quest;
import mchorse.mappet.api.quests.objectives.CollectObjective;
import mchorse.mappet.api.quests.objectives.KillObjective;
import mchorse.mappet.api.quests.rewards.CommandReward;
import mchorse.mappet.api.quests.rewards.ItemReward;
import mchorse.mappet.client.gui.framework.UIContext;
import mchorse.mappet.client.gui.framework.UIElement;
import mchorse.mappet.client.gui.framework.UITheme;
import mchorse.mappet.client.gui.framework.elements.UIButton;
import mchorse.mappet.client.gui.framework.elements.UITextbox;
import mchorse.mappet.client.gui.framework.elements.UIToggle;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.network.chat.Component;

/**
 * Visual Quest editor panel embedded inside MappetDashboardScreen.
 */
public class UIQuestEditor extends UIElement {
    private static final String KEY = "mappet.gui.quests.";
    private final Quest quest = new Quest();
    private UITextbox titleBox;
    private UITextbox storyBox;
    private UIToggle cancelableToggle;
    private UIToggle instantToggle;
    private UIToggle visibleToggle;
    private UIButton addKillBtn;
    private UIButton addCollectBtn;
    private UIButton addItemRewardBtn;
    private UIButton addCmdRewardBtn;
    private UIButton clearObjBtn;

    public UIQuestEditor() {
        this.titleBox = this.add(new UITextbox("", v -> this.quest.title = v));
        this.storyBox = this.add(new UITextbox("", v -> this.quest.story = v));
        this.cancelableToggle = this.add(new UIToggle(label("cancelable"), true, v -> this.quest.cancelable = v));
        this.instantToggle = this.add(new UIToggle(label("instant"), false, v -> this.quest.instant = v));
        this.visibleToggle = this.add(new UIToggle(label("visible").trim(), true, v -> this.quest.visible = v));

        this.addKillBtn = this.add(new UIButton(label("objectives.context.add_kill"), b -> this.quest.objectives.add(new KillObjective())).color(UITheme.ACCENT));
        this.addCollectBtn = this.add(new UIButton(label("objectives.context.add_collect"), b -> this.quest.objectives.add(new CollectObjective())).color(UITheme.ACCENT));
        this.addItemRewardBtn = this.add(new UIButton(label("rewards.context.add_item"), b -> this.quest.rewards.add(new ItemReward())).color(UITheme.POSITIVE));
        this.addCmdRewardBtn = this.add(new UIButton(label("rewards.context.add_command"), b -> this.quest.rewards.add(new CommandReward())).color(UITheme.POSITIVE));
        this.clearObjBtn = this.add(new UIButton(label("clear_all"), b -> {
            this.quest.objectives.clear();
            this.quest.rewards.clear();
        }).color(UITheme.NEGATIVE));
    }

    public void loadJson(String json) {
        try {
            this.quest.deserializeNBT(NBTToJsonLike.parse(json));
        } catch (Exception ignored) {}
        this.titleBox.setText(this.quest.title);
        this.storyBox.setText(this.quest.story);
        this.cancelableToggle.setValue(this.quest.cancelable);
        this.instantToggle.setValue(this.quest.instant);
        this.visibleToggle.setValue(this.quest.visible);
    }

    public String toJson() {
        return NBTToJsonLike.toJsonLike(this.quest.serializeNBT());
    }

    private void layoutWidgets() {
        int x = this.area.x + 10;
        int w = Math.max(120, this.area.w - 20);
        int y = this.area.y + 22;
        this.titleBox.bounds(x, y, w, 18);
        y += 32;
        this.storyBox.bounds(x, y, w, 18);
        y += 26;
        int half = (w - 4) / 2;
        this.cancelableToggle.bounds(x, y, half, 18);
        this.instantToggle.bounds(x + half + 4, y, half, 18);
        this.visibleToggle.bounds(x, y + 20, w, 18);
        y += 28;
        y += 14;
        int bw = (w - 8) / 3;
        this.addKillBtn.bounds(x, y, bw, 18);
        this.addCollectBtn.bounds(x + bw + 4, y, bw, 18);
        this.clearObjBtn.bounds(x + (bw + 4) * 2, y, bw, 18);
        this.addItemRewardBtn.bounds(x, y + 20, half, 18);
        this.addCmdRewardBtn.bounds(x + half + 4, y + 20, half, 18);
    }

    @Override
    protected void renderSelf(UIContext ctx) {
        this.layoutWidgets();
        ctx.box(this.area, UITheme.BG_PANEL);
        ctx.outline(this.area, UITheme.BORDER);

        int x = this.area.x + 10;
        ctx.text(label("title"), x, this.area.y + 10, UITheme.TEXT);
        ctx.text(label("description"), x, this.area.y + 42, UITheme.TEXT);

        int listY = this.area.y + 165;
        ctx.text(label("objectives.title") + " (" + this.quest.objectives.size() + ")", x, listY, UITheme.TEXT);
        listY += 13;
        for (int i = 0; i < this.quest.objectives.size() && listY < this.area.ey() - 40; i++) {
            ctx.text("  " + (i + 1) + ". " + this.quest.objectives.get(i).stringify(null), x, listY, UITheme.TEXT);
            listY += 11;
        }
        listY += 6;
        ctx.text(label("rewards.title") + " (" + this.quest.rewards.size() + ")", x, listY, UITheme.TEXT);
        listY += 13;
        for (int i = 0; i < this.quest.rewards.size() && listY < this.area.ey() - 12; i++) {
            var r = this.quest.rewards.get(i);
            String desc = r instanceof ItemReward ir ? (ir.itemId + " x" + ir.count)
                    : (r instanceof CommandReward cr ? ("/" + cr.command) : r.getClass().getSimpleName());
            ctx.text("  " + (i + 1) + ". " + desc, x, listY, UITheme.TEXT);
            listY += 11;
        }
    }

    private static String label(String key) { return Component.translatable(KEY + key).getString(); }
}

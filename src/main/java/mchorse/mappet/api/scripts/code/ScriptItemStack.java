package mchorse.mappet.api.scripts.code;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Script wrapper around Minecraft 1.21.1 ItemStack (using DataComponents).
 */
public class ScriptItemStack {
    private final ItemStack stack;

    public ScriptItemStack(ItemStack stack) {
        this.stack = stack == null ? ItemStack.EMPTY : stack;
    }

    public ItemStack getMinecraftItemStack() {
        return this.stack;
    }

    public boolean isEmpty() {
        return this.stack.isEmpty();
    }

    public String getId() {
        return BuiltInRegistries.ITEM.getKey(this.stack.getItem()).toString();
    }

    public int getCount() {
        return this.stack.getCount();
    }

    public void setCount(int count) {
        this.stack.setCount(Math.max(0, count));
    }

    public int getMaxStackSize() {
        return this.stack.getMaxStackSize();
    }

    public String getDisplayName() {
        return this.stack.getHoverName().getString();
    }

    public void setDisplayName(String name) {
        if (name == null || name.isEmpty()) {
            this.stack.remove(DataComponents.CUSTOM_NAME);
        } else {
            this.stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        }
    }

    public ScriptItemStack copy() {
        return new ScriptItemStack(this.stack.copy());
    }

    public void setScriptTrigger(String eventKey, String scriptId, String functionName) {
        var trigger = new mchorse.mappet.api.triggers.Trigger();
        var block = new mchorse.mappet.api.triggers.blocks.ScriptTriggerBlock();
        block.script = scriptId == null ? "" : scriptId;
        block.function = (functionName == null || functionName.isBlank()) ? "main" : functionName;
        trigger.blocks.add(block);
        ScriptedItemHelper.setTrigger(this.stack, eventKey, trigger);
    }
}

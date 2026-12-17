package mchorse.mappet.api.scripts.code;

import mchorse.mappet.api.triggers.Trigger;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * Helper for attaching Mappet scripted triggers (right_click, attack, etc.) to any ItemStack
 * using 1.21.1 DataComponents.CUSTOM_DATA.
 */
public class ScriptedItemHelper {
    public static final String ROOT_KEY = "MappetScriptedItem";

    public static boolean isScripted(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && data.contains(ROOT_KEY);
    }

    public static Trigger getTrigger(ItemStack stack, String eventKey) {
        if (!isScripted(stack)) return null;
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag root = data.copyTag().getCompound(ROOT_KEY);
        if (!root.contains(eventKey)) return null;
        Trigger trigger = new Trigger();
        trigger.deserializeNBT(root.getCompound(eventKey));
        return trigger;
    }

    public static void setTrigger(ItemStack stack, String eventKey, Trigger trigger) {
        if (stack == null || stack.isEmpty() || trigger == null) return;
        CustomData existing = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        CompoundTag full = existing.copyTag();
        CompoundTag root = full.getCompound(ROOT_KEY);
        root.put(eventKey, trigger.serializeNBT());
        full.put(ROOT_KEY, root);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(full));
    }
}

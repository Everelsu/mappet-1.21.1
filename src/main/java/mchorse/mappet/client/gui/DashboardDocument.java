package mchorse.mappet.client.gui;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

import java.util.Objects;

/** Applies changes from a typed form without replacing fields outside its projection. */
final class DashboardDocument {
    private DashboardDocument() {}

    static void merge(CompoundTag document, CompoundTag before, CompoundTag after) {
        for (String key : before.getAllKeys()) {
            if (!after.contains(key)) document.remove(key);
        }
        for (String key : after.getAllKeys()) {
            Tag old = before.get(key);
            Tag value = after.get(key);
            if (Objects.equals(old, value)) continue;
            if (old instanceof CompoundTag oldChild && value instanceof CompoundTag newChild
                    && document.get(key) instanceof CompoundTag child) {
                merge(child, oldChild, newChild);
            } else {
                document.put(key, value.copy());
            }
        }
    }
}

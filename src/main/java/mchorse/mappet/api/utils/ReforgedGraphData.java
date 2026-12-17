package mchorse.mappet.api.utils;

import mchorse.mappet.api.triggers.Trigger;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/** Translates Reforged trigger block properties to the NeoForge runtime's fields. */
public final class ReforgedGraphData {
    private static final String[] TARGETS = {"GLOBAL", "SUBJECT", "OBJECT", "SELECTOR", "PLAYER", "NPC"};
    private static final String[] COMPARISONS = {"LESS", "LESS_THAN", "EQUALS", "GREATER_THAN", "GREATER", "IS_TRUE", "IS_FALSE"};
    private static final String[] TIME_CHECKS = {"DAY", "NIGHT", "RANGE"};

    private ReforgedGraphData() {}

    public static CompoundTag readTrigger(CompoundTag original) {
        CompoundTag trigger = original.copy();
        ListTag blocks = trigger.getList("Blocks", Tag.TAG_COMPOUND);
        for (String legacyKey : new String[]{"Sound", "Trigger", "Command", "Dialogue", "Script"}) {
            if (!trigger.contains(legacyKey, Tag.TAG_STRING)) continue;
            CompoundTag block = new CompoundTag();
            String type = legacyKey.equals("Trigger") ? "event" : legacyKey.toLowerCase(java.util.Locale.ROOT);
            block.putString("Type", type);
            block.putString("String", trigger.getString(legacyKey));
            if (legacyKey.equals("Script") && trigger.contains("ScriptFunction")) {
                block.putString("Function", trigger.getString("ScriptFunction"));
            }
            blocks.add(block);
        }
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag block = blocks.getCompound(i);
            String type = block.getString("Type");
            String key = switch (type) {
                case "command" -> "Command";
                case "dialogue" -> "Dialogue";
                case "event" -> "Event";
                case "script" -> "Script";
                case "sound" -> "Sound";
                default -> "";
            };
            if (!key.isEmpty() && !block.contains("String") && block.contains(key, Tag.TAG_STRING)) {
                block.putString("String", block.getString(key));
            }
            if (block.contains("Delay", Tag.TAG_ANY_NUMERIC) && !block.contains("Frequency")) {
                block.putInt("Frequency", block.getInt("Delay"));
            }
            if (type.equals("state") && block.contains("State", Tag.TAG_STRING)) {
                block.putString("Id", block.getString("State"));
                if (block.contains("Mode", Tag.TAG_ANY_NUMERIC)) {
                    String mode = switch (block.getInt("Mode")) {
                        case 0 -> "ADD";
                        case 2 -> "REMOVE";
                        default -> "SET";
                    };
                    block.putString("Mode", mode);
                }
                if (block.contains("Value", Tag.TAG_STRING)) {
                    block.putString("Value", StringTag.quoteAndEscape(block.getString("Value")));
                } else {
                    block.putString("Value", Double.toString(block.getDouble("Value")));
                }
                CompoundTag target = block.getCompound("Target");
                if (target.contains("Target", Tag.TAG_ANY_NUMERIC)) {
                    int index = target.getInt("Target");
                    target.putString("Target", index >= 0 && index < TARGETS.length ? TARGETS[index] : "GLOBAL");
                    block.put("Target", target);
                }
            }
        }
        trigger.put("Blocks", blocks);
        return trigger;
    }

    public static boolean hasUnknownBlocks(CompoundTag trigger, Trigger decoded) {
        return trigger.getList("Blocks", Tag.TAG_COMPOUND).size() != decoded.blocks.size();
    }

    public static boolean translateConditions(CompoundTag checker) {
        ListTag blocks = checker.getCompound("Condition").getList("Blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag block = blocks.getCompound(i);
            String type = block.getString("Type");
            if (type.equals("state") && block.contains("Comparison", Tag.TAG_ANY_NUMERIC)) {
                if (!translateStateCondition(block)) return false;
            }
            if (type.equals("world_time") && block.contains("Check", Tag.TAG_ANY_NUMERIC)) {
                int check = block.getInt("Check");
                if (check < 0 || check >= TIME_CHECKS.length) return false;
                block.putString("Check", TIME_CHECKS[check]);
            }
            if (block.contains("Target", Tag.TAG_ANY_NUMERIC) || block.contains("Quest", Tag.TAG_ANY_NUMERIC)
                    || block.contains("Faction", Tag.TAG_ANY_NUMERIC)) return false;
        }
        return true;
    }

    private static boolean translateStateCondition(CompoundTag block) {
        int comparisonIndex = block.getInt("Comparison");
        int targetIndex = block.getInt("Target");
        if (comparisonIndex < 0 || comparisonIndex >= COMPARISONS.length
                || targetIndex < 0 || targetIndex >= TARGETS.length) return false;
        CompoundTag comparison = new CompoundTag();
        comparison.putString("Comparison", COMPARISONS[comparisonIndex]);
        comparison.putDouble("Value", block.getDouble("Value"));
        CompoundTag target = new CompoundTag();
        target.putString("Target", TARGETS[targetIndex]);
        target.putString("Selector", block.getString("Selector"));
        block.put("Target", target);
        block.put("Comparison", comparison);
        return true;
    }
}

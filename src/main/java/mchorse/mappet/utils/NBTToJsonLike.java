package mchorse.mappet.utils;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Reads and writes CompoundTag to human-readable JSON-like SNBT files,
 * keeping compatibility with Mappet's folder-based JSON storage.
 */
public class NBTToJsonLike {
    public static CompoundTag read(File file) throws IOException, CommandSyntaxException {
        String content = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        return parse(content);
    }

    public static CompoundTag parse(String content) throws CommandSyntaxException {
        if (content == null || content.isBlank()) {
            return new CompoundTag();
        }
        return TagParser.parseTag(content);
    }

    public static void write(File file, CompoundTag tag) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        String formatted = toJsonLike(tag);
        Files.writeString(file.toPath(), formatted, StandardCharsets.UTF_8);
    }

    public static String toJsonLike(CompoundTag tag) {
        StringBuilder sb = new StringBuilder();
        writeCompound(sb, tag, 0);
        return sb.toString();
    }

    private static void writeCompound(StringBuilder sb, CompoundTag tag, int indent) {
        List<String> keys = new ArrayList<>(tag.getAllKeys());
        Collections.sort(keys);

        if (keys.isEmpty()) {
            sb.append("{}");
            return;
        }

        sb.append("{\n");
        for (int i = 0; i < keys.size(); i++) {
            String key = keys.get(i);
            indent(sb, indent + 1);
            sb.append(StringTag.quoteAndEscape(key)).append(": ");
            Tag value = tag.get(key);
            writeTag(sb, value, indent + 1);
            if (i < keys.size() - 1) {
                sb.append(',');
            }
            sb.append('\n');
        }
        indent(sb, indent);
        sb.append('}');
    }

    private static void writeList(StringBuilder sb, ListTag list, int indent) {
        if (list.isEmpty()) {
            sb.append("[]");
            return;
        }
        sb.append("[\n");
        for (int i = 0; i < list.size(); i++) {
            indent(sb, indent + 1);
            writeTag(sb, list.get(i), indent + 1);
            if (i < list.size() - 1) {
                sb.append(',');
            }
            sb.append('\n');
        }
        indent(sb, indent);
        sb.append(']');
    }

    private static void writeTag(StringBuilder sb, Tag tag, int indent) {
        if (tag instanceof CompoundTag compound) {
            writeCompound(sb, compound, indent);
        } else if (tag instanceof ListTag list) {
            writeList(sb, list, indent);
        } else if (tag instanceof StringTag || tag instanceof NumericTag) {
            sb.append(tag.getAsString() != null && tag instanceof StringTag ? StringTag.quoteAndEscape(tag.getAsString()) : tag.toString());
        } else if (tag != null) {
            sb.append(tag.toString());
        } else {
            sb.append("\"\"");
        }
    }

    private static void indent(StringBuilder sb, int level) {
        for (int i = 0; i < level; i++) {
            sb.append("    ");
        }
    }
}

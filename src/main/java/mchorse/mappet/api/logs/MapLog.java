package mchorse.mappet.api.logs;

import mchorse.mappet.MappetConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;

public final class MapLog {
    private static final int CAPACITY = 128;
    private static final int LIMIT = 400;
    private final Deque<Entry> entries = new ArrayDeque<>();

    public void error(String message) { this.add("ERROR", message); }
    public void warning(String message) { this.add("WARNING", message); }
    public void info(String message) { this.add("INFO", message); }
    public void debug(String message) { this.add("DEBUG", message); }

    private synchronized void add(String level, String message) {
        try {
            if (!MappetConfig.ENABLE_LOGS.get()) return;
        } catch (IllegalStateException ignored) {
            // The common config may not be loaded yet in tests.
        }
        if (message == null) message = "";
        if (this.entries.size() == CAPACITY) this.entries.removeFirst();
        if (message.length() > LIMIT) message = message.substring(0, LIMIT - 1) + "…";
        this.entries.addLast(new Entry(Instant.now().toEpochMilli(), level, message.replace('\r', ' ').replace('\n', ' ')));
    }

    public synchronized CompoundTag snapshot() {
        CompoundTag result = new CompoundTag();
        ListTag list = new ListTag();
        for (Entry entry : this.entries.reversed()) {
            CompoundTag tag = new CompoundTag();
            tag.putLong("Time", entry.time);
            tag.putString("Level", entry.level);
            tag.putString("Message", entry.message);
            list.add(tag);
        }
        result.put("Entries", list);
        return result;
    }

    private record Entry(long time, String level, String message) {}
}

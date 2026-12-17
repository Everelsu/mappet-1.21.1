package mchorse.mappet.api.utils;

import com.mojang.brigadier.StringReader;
import mchorse.mappet.Mappet;
import net.minecraft.commands.CommandResultCallback;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Execution context passed to triggers, conditions, events, dialogues, and scripts.
 */
public class DataContext {
    private static final Pattern VAR_PATTERN = Pattern.compile("\\$\\{([^}]+)}");

    public ServerLevel world;
    public MinecraftServer server;
    public Entity subject;
    public Entity object;
    public Vec3 pos;

    private final Map<String, Object> values = new HashMap<>();
    private boolean canceled;

    public DataContext(ServerLevel world) {
        this.world = world;
        this.server = world != null ? world.getServer() : null;
    }

    public DataContext(Entity subject) {
        this(subject != null && subject.level() instanceof ServerLevel sl ? sl : null);
        this.subject = subject;
        if (subject != null) {
            this.pos = subject.position();
        }
    }

    public DataContext(Entity subject, Entity object) {
        this(subject);
        this.object = object;
    }

    public DataContext(MinecraftServer server) {
        this.server = server;
        this.world = server != null ? server.overworld() : null;
    }

    public DataContext set(String key, Object value) {
        this.values.put(key, value);
        return this;
    }

    public Object getValue(String key) {
        return this.values.get(key);
    }

    public Map<String, Object> getValues() {
        return this.values;
    }

    public DataContext copy() {
        DataContext copy = new DataContext(this.world);
        copy.server = this.server;
        copy.subject = this.subject;
        copy.object = this.object;
        copy.pos = this.pos;
        copy.values.putAll(this.values);
        copy.canceled = this.canceled;
        return copy;
    }

    public void cancel() {
        this.canceled = true;
    }

    public boolean isCanceled() {
        return this.canceled;
    }

    public ServerPlayer getPlayer() {
        if (this.subject instanceof ServerPlayer sp) {
            return sp;
        }
        if (this.object instanceof ServerPlayer sp) {
            return sp;
        }
        return null;
    }

    public Entity getNpc() {
        if (this.subject != null && !(this.subject instanceof ServerPlayer)) {
            return this.subject;
        }
        if (this.object != null && !(this.object instanceof ServerPlayer)) {
            return this.object;
        }
        return null;
    }

    public Vec3 getPosition() {
        if (this.pos != null) {
            return this.pos;
        }
        if (this.subject != null) {
            return this.subject.position();
        }
        if (this.object != null) {
            return this.object.position();
        }
        return Vec3.ZERO;
    }

    public DataContext setPos(BlockPos pos) {
        this.pos = Vec3.atCenterOf(pos);
        return this;
    }

    public CommandSourceStack getCommandSource() {
        if (this.subject != null) {
            return this.subject.createCommandSourceStack().withPermission(4).withSuppressedOutput();
        }
        ServerLevel level = this.world != null ? this.world : (this.server != null ? this.server.overworld() : null);
        Vec3 position = this.getPosition();
        return new CommandSourceStack(
                CommandSource.NULL,
                position,
                Vec2.ZERO,
                level,
                4,
                "Mappet",
                Component.literal("Mappet"),
                this.server,
                null
        );
    }

    public int execute(String command) {
        return this.execute(command, CommandResultCallback.EMPTY);
    }

    public int execute(String command, CommandResultCallback callback) {
        if (this.server == null || command == null || command.isBlank()) {
            return 0;
        }
        String processed = this.process(command.trim());
        if (processed.startsWith("/")) {
            processed = processed.substring(1);
        }
        try {
            this.server.getCommands().performPrefixedCommand(this.getCommandSource().withCallback(callback), processed);
            return 1;
        } catch (Exception e) {
            Mappet.LOGGER.error("Failed to execute command '{}'", processed, e);
            return 0;
        }
    }

    public Entity resolveSelector(String selector) {
        if (selector == null || selector.isBlank() || this.server == null) {
            return null;
        }
        try {
            String processed = this.process(selector.trim());
            EntitySelectorParser parser = new EntitySelectorParser(new StringReader(processed), true);
            EntitySelector parsed = parser.parse();
            List<? extends Entity> entities = parsed.findEntities(this.getCommandSource());
            return entities.isEmpty() ? null : entities.getFirst();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Substitutes ${var} placeholders from context values and global/subject states.
     */
    public String process(String text) {
        if (text == null || !text.contains("${")) {
            return text;
        }
        Matcher matcher = VAR_PATTERN.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1).trim();
            Object val = this.values.get(key);
            if (val == null && Mappet.states != null && Mappet.states.has(key)) {
                val = Mappet.states.isString(key) ? Mappet.states.getString(key) : Mappet.states.getNumber(key);
            }
            String replacement = val != null ? String.valueOf(val) : matcher.group(0);
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}

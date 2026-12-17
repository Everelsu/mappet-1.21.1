package mchorse.mappet.api.scripts;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.scripts.code.ScriptEvent;
import mchorse.mappet.api.scripts.code.ScriptFactory;
import mchorse.mappet.api.utils.DataContext;
import mchorse.mappet.api.utils.manager.FolderManager;
import net.minecraft.nbt.CompoundTag;
import org.openjdk.nashorn.api.scripting.NashornScriptEngineFactory;

import javax.script.Bindings;
import javax.script.Invocable;
import javax.script.ScriptContext;
import javax.script.ScriptEngine;
import javax.script.ScriptException;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Manages Mappet JavaScript files and executes them using OpenJDK Nashorn Core on Java 21.
 * Supports `import "local_file.js"` directives, scheduled script tasks, and REPL evaluation.
 */
public class ScriptManager extends FolderManager<Script> {
    private static final Pattern IMPORT_PATTERN = Pattern.compile("(?m)^\\s*import\\s+[\"']([^\"']+)[\"']\\s*;?");

    private final NashornScriptEngineFactory engineFactory = new NashornScriptEngineFactory();
    private final javax.script.ScriptEngineManager jsr223Manager = new javax.script.ScriptEngineManager();
    private final ScriptFactory scriptFactory = new ScriptFactory();
    private final Map<String, Object> globalStorage = new HashMap<>();
    private final List<ScheduledTask> scheduledTasks = new ArrayList<>();

    public ScriptManager(File folder) {
        super(folder);
    }

    private ScriptEngine createEngine(boolean kotlin) {
        ScriptEngine engine;
        if (kotlin) {
            engine = this.jsr223Manager.getEngineByExtension("kts");
            if (engine == null) {
                engine = this.jsr223Manager.getEngineByName("kotlin");
            }
            if (engine == null) {
                throw new IllegalStateException("Kotlin JSR-223 script engine (.kts) is not installed on classpath (install Kotlin for Forge / kotlin-scripting-jsr223)");
            }
        } else {
            engine = this.engineFactory.getScriptEngine(new String[]{"--language=es6", "-scripting"});
        }
        Bindings bindings = engine.getBindings(ScriptContext.ENGINE_SCOPE);
        bindings.put("mappet", this.scriptFactory);
        bindings.put("global", this.globalStorage);
        return engine;
    }

    public boolean isKotlinAvailable() {
        return this.jsr223Manager.getEngineByExtension("kts") != null
                || this.jsr223Manager.getEngineByName("kotlin") != null;
    }

    private boolean isKotlinScript(String id) {
        if (id != null && id.endsWith(".kts")) return true;
        File kts = this.folder != null ? new File(this.folder, id + ".kts") : null;
        return kts != null && kts.exists();
    }

    @Override
    protected String getExtension() {
        return ".js";
    }

    @Override
    public Script create(String id, CompoundTag tag) {
        Script script = new Script();
        script.setId(id);
        if (tag != null) {
            script.deserializeNBT(tag);
        }
        return script;
    }

    @Override
    public File getFile(String name) {
        if (name == null || name.isBlank()) return null;
        if (name.endsWith(".kts")) {
            File base = super.getFile(name.substring(0, name.length() - 4));
            if (base == null) return null;
            return new File(base.getParentFile(), base.getName().replaceAll("\\.js$", ".kts"));
        }
        if (name.endsWith(".js")) {
            return super.getFile(name.substring(0, name.length() - 3));
        }
        File js = super.getFile(name);
        if (js == null) return null;
        File kts = new File(js.getParentFile(), js.getName().replaceAll("\\.js$", ".kts"));
        return kts.exists() ? kts : js;
    }

    @Override
    protected void recursiveFind(Set<String> set, File folder, String prefix) {
        File[] files = folder.listFiles();
        if (files == null) return;
        for (File file : files) {
            String name = file.getName();
            if (file.isFile() && (name.endsWith(".js") || name.endsWith(".kts"))) {
                String key = name.endsWith(".js") ? name.substring(0, name.length() - 3) : name;
                set.add(prefix + key);
            } else if (file.isDirectory()) {
                File[] children = file.listFiles();
                if (children != null && children.length > 0) {
                    this.recursiveFind(set, file, prefix + name + "/");
                } else {
                    set.add(prefix + name + "/");
                }
            }
        }
    }

    @Override
    public Script load(String id) {
        File file = this.getFile(id);
        if (file == null || !file.exists()) {
            return null;
        }
        try {
            Script script = new Script();
            script.setId(id);
            script.code = Files.readString(file.toPath(), StandardCharsets.UTF_8);
            return script;
        } catch (Exception e) {
            Mappet.LOGGER.error("Failed to load script '{}'", id, e);
            return null;
        }
    }

    @Override
    public boolean save(String id, CompoundTag tag) {
        Script script = this.create(id, tag);
        return this.save(id, script);
    }

    public boolean save(String id, Script script) {
        File file = this.getFile(id);
        if (file == null) {
            return false;
        }
        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            Files.writeString(file.toPath(), script.code == null ? "" : script.code, StandardCharsets.UTF_8);
            return true;
        } catch (Exception e) {
            Mappet.LOGGER.error("Failed to save script '{}'", id, e);
            return false;
        }
    }

    /**
     * Resolves `import "other.js"` statements recursively, preventing circular imports.
     */
    private String resolveImports(String code, Set<String> visited) {
        Matcher matcher = IMPORT_PATTERN.matcher(code);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            String target = matcher.group(1).trim();
            if (target.endsWith(".js")) {
                target = target.substring(0, target.length() - 3);
            }
            String replacement = "";
            if (visited.add(target)) {
                Script imported = this.load(target);
                if (imported != null) {
                    replacement = this.resolveImports(imported.code, visited);
                } else {
                    Mappet.LOGGER.warn("Mappet script import not found: '{}'", target);
                }
            }
            matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    public Object execute(String id, String function, DataContext context) throws ScriptException, NoSuchMethodException {
        Script script = this.load(id);
        if (script == null) {
            Mappet.LOGGER.warn("Mappet script '{}' does not exist", id);
            return null;
        }

        Set<String> visited = new HashSet<>();
        visited.add(id);
        boolean kotlin = this.isKotlinScript(id);
        String resolvedCode = kotlin ? script.code : this.resolveImports(script.code, visited);

        ScriptEngine engine = this.createEngine(kotlin);
        ScriptEvent event = new ScriptEvent(context, id, function);
        engine.put("c", event);
        Object evalResult = engine.eval(resolvedCode);

        if (!kotlin && function != null && !function.isBlank() && engine instanceof Invocable invocable) {
            return invocable.invokeFunction(function, event);
        }
        return evalResult;
    }

    public Object executeInline(String code, DataContext context) throws ScriptException {
        ScriptEngine engine = this.createEngine(false);
        ScriptEvent event = new ScriptEvent(context, "<inline>", "main");
        engine.put("c", event);
        return engine.eval(code);
    }

    public String repl(String code, DataContext context) {
        try {
            Object result = this.executeInline(code, context);
            return result == null ? "undefined" : String.valueOf(result);
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    /* Scheduled execution (ticked on ServerTickEvent) */

    public void schedule(int delayTicks, String scriptId, String function, DataContext context) {
        this.scheduledTasks.add(new ScheduledTask(Math.max(0, delayTicks), () -> {
            try {
                this.execute(scriptId, function, context);
            } catch (Exception e) {
                Mappet.LOGGER.error("Error running scheduled script '{}::{}'", scriptId, function, e);
            }
        }));
    }

    public void scheduleRunnable(int delayTicks, Runnable runnable) {
        if (runnable != null) {
            this.scheduledTasks.add(new ScheduledTask(Math.max(0, delayTicks), runnable));
        }
    }

    public void tick() {
        if (this.scheduledTasks.isEmpty()) {
            return;
        }
        List<Runnable> ready = new ArrayList<>();
        Iterator<ScheduledTask> it = this.scheduledTasks.iterator();
        while (it.hasNext()) {
            ScheduledTask task = it.next();
            task.ticksLeft--;
            if (task.ticksLeft <= 0) {
                ready.add(task.action);
                it.remove();
            }
        }
        for (Runnable action : ready) {
            try {
                action.run();
            } catch (Exception e) {
                Mappet.LOGGER.error("Error executing scheduled Mappet task", e);
            }
        }
    }

    public void clearScheduled() {
        this.scheduledTasks.clear();
    }

    private static class ScheduledTask {
        int ticksLeft;
        final Runnable action;

        ScheduledTask(int ticksLeft, Runnable action) {
            this.ticksLeft = ticksLeft;
            this.action = action;
        }
    }
}

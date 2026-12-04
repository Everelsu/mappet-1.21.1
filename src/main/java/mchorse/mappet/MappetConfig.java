package mchorse.mappet;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Mod configuration for Mappet (NeoForge 1.21.1).
 */
public class MappetConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue GENERAL_DATA_CACHING;
    public static final ModConfigSpec.IntValue EVENT_MAX_EXECUTIONS;
    public static final ModConfigSpec.BooleanValue NPCS_PEACEFUL_DAMAGE;
    public static final ModConfigSpec.BooleanValue NPCS_TOOL_ONLY_OP;
    public static final ModConfigSpec.BooleanValue NPCS_TOOL_ONLY_CREATIVE;
    public static final ModConfigSpec.BooleanValue ENABLE_LOGS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("general");
        GENERAL_DATA_CACHING = builder
                .comment("Enable in-memory caching for Mappet JSON data files")
                .define("dataCaching", true);
        EVENT_MAX_EXECUTIONS = builder
                .comment("Maximum node executions per event run to prevent infinite loops")
                .defineInRange("eventMaxExecutions", 10000, 100, 1_000_000);
        ENABLE_LOGS = builder
                .comment("Enable Mappet script & event logger")
                .define("enableLogs", true);
        builder.pop();

        builder.push("npcs");
        NPCS_PEACEFUL_DAMAGE = builder
                .comment("Allow NPCs to deal damage in peaceful difficulty")
                .define("peacefulDamage", true);
        NPCS_TOOL_ONLY_OP = builder
                .comment("Restrict NPC Tool usage to server operators")
                .define("toolOnlyOp", true);
        NPCS_TOOL_ONLY_CREATIVE = builder
                .comment("Restrict NPC Tool usage to creative mode")
                .define("toolOnlyCreative", false);
        builder.pop();

        SPEC = builder.build();
    }

    public static boolean isDataCachingEnabled() {
        try {
            return GENERAL_DATA_CACHING.get();
        } catch (IllegalStateException e) {
            return true;
        }
    }

    public static int getEventMaxExecutions() {
        try {
            return EVENT_MAX_EXECUTIONS.get();
        } catch (IllegalStateException e) {
            return 10000;
        }
    }
}

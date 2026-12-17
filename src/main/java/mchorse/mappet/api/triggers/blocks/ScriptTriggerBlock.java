package mchorse.mappet.api.triggers.blocks;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.utils.DataContext;
import net.minecraft.nbt.CompoundTag;

public class ScriptTriggerBlock extends AbstractTriggerBlock {
    public String script = "";
    public String function = "main";
    public boolean inline = false;
    public String code = "";

    @Override
    protected void execute(DataContext context) {
        if (Mappet.scripts == null) {
            return;
        }
        try {
            if (this.inline) {
                if (!this.code.isBlank()) {
                    Mappet.scripts.executeInline(this.code, context);
                }
            } else if (!this.script.isBlank()) {
                Mappet.scripts.execute(this.script, this.function.isBlank() ? "main" : this.function, context);
            }
        } catch (Exception e) {
            if (Mappet.mapLog != null) Mappet.mapLog.error("Script " + (this.inline ? "<inline>" : this.script) + ": " + e.getMessage());
            Mappet.LOGGER.error("Error executing script trigger '{}'", this.inline ? "<inline>" : this.script, e);
        }
    }

    @Override
    public boolean isEmpty() {
        return this.inline ? this.code.isBlank() : this.script.isBlank();
    }

    @Override
    public String stringify() {
        return this.inline ? "<inline>" : (this.script + "::" + this.function);
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = super.serializeNBT();
        tag.putString("String", this.script);
        tag.putString("Function", this.function);
        tag.putBoolean("Inline", this.inline);
        if (this.inline) {
            tag.putString("Code", this.code);
        }
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        super.deserializeNBT(tag);
        this.script = tag.getString("String");
        this.function = tag.contains("Function") ? tag.getString("Function") : "main";
        this.inline = tag.getBoolean("Inline");
        this.code = tag.getString("Code");
    }
}

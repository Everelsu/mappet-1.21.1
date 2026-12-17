package mchorse.mappet.api.scripts.code;

import mchorse.mappet.Mappet;
import mchorse.mappet.api.states.States;
import mchorse.mappet.api.logs.MapLog;
import mchorse.mappet.api.ui.UI;
import mchorse.mappet.utils.NBTToJsonLike;
import net.minecraft.nbt.CompoundTag;

/**
 * Global `mappet` factory object exposed to JavaScript scripts.
 */
public class ScriptFactory {
    public final ScriptMath math = new ScriptMath();

    public ScriptVector createPos(double x, double y, double z) {
        return new ScriptVector(x, y, z);
    }

    public ScriptItemStack createItem(String itemId, int count) {
        var rl = net.minecraft.resources.ResourceLocation.tryParse(itemId);
        if (rl == null) return new ScriptItemStack(net.minecraft.world.item.ItemStack.EMPTY);
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.get(rl);
        return new ScriptItemStack(new net.minecraft.world.item.ItemStack(item, Math.max(1, count)));
    }

    public UI createUI(String handlerScript, String handlerFunction) {
        UI ui = new UI();
        ui.handlerScript = handlerScript == null ? "" : handlerScript;
        ui.handlerFunction = handlerFunction == null ? "handler" : handlerFunction;
        return ui;
    }

    public UI createUI(String handlerScript) {
        return this.createUI(handlerScript, "handler");
    }

    public UI createUI() {
        return new UI();
    }

    public CompoundTag createCompound() {
        return new CompoundTag();
    }

    public CompoundTag createCompound(String snbt) {
        try {
            return NBTToJsonLike.parse(snbt);
        } catch (Exception e) {
            return new CompoundTag();
        }
    }

    public MapLog getLogger() { return Mappet.mapLog; }

    public States getStates() {
        return Mappet.states;
    }

    public String style(String... codes) {
        StringBuilder sb = new StringBuilder();
        for (String code : codes) {
            if (code != null && !code.isEmpty()) {
                sb.append('\u00A7').append(code);
            }
        }
        return sb.toString();
    }
}

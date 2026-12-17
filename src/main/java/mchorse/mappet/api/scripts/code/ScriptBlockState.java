package mchorse.mappet.api.scripts.code;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Optional;

/**
 * Script wrapper around Minecraft 1.21.1 BlockState.
 */
public class ScriptBlockState {
    private final BlockState state;

    public ScriptBlockState(BlockState state) {
        this.state = state;
    }

    public BlockState getMinecraftBlockState() {
        return this.state;
    }

    public String getBlockId() {
        return BuiltInRegistries.BLOCK.getKey(this.state.getBlock()).toString();
    }

    public boolean isAir() {
        return this.state.isAir();
    }

    public String getProperty(String name) {
        for (Property<?> prop : this.state.getProperties()) {
            if (prop.getName().equals(name)) {
                return this.state.getValue(prop).toString();
            }
        }
        return "";
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public ScriptBlockState withProperty(String name, String value) {
        for (Property prop : this.state.getProperties()) {
            if (prop.getName().equals(name)) {
                Optional parsed = prop.getValue(value);
                if (parsed.isPresent()) {
                    return new ScriptBlockState(this.state.setValue(prop, (Comparable) parsed.get()));
                }
            }
        }
        return this;
    }
}

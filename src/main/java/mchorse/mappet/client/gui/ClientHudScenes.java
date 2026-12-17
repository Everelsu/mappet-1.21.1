package mchorse.mappet.client.gui;

import mchorse.mappet.api.huds.HudScene;
import mchorse.mappet.api.huds.HudScene.Layer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class ClientHudScenes {
    private static final Map<String, Running> SCENES = new LinkedHashMap<>();
    private static final Map<Layer, LivingEntity> ENTITIES = new WeakHashMap<>();

    private ClientHudScenes() {}

    public static void receive(String action, String id, int index, CompoundTag tag) {
        switch (action) {
            case "setup" -> {
                HudScene scene = new HudScene();
                scene.deserializeNBT(tag);
                SCENES.put(id, new Running(scene));
            }
            case "close" -> {
                if (id.equals("*")) clear();
                else SCENES.remove(id);
            }
            case "morph" -> {
                Running running = SCENES.get(id);
                if (running != null && index >= 0 && index < running.scene.layers.size()) {
                    Layer layer = running.scene.layers.get(index);
                    layer.morph = tag.copy();
                    ENTITIES.remove(layer);
                }
            }
        }
    }

    static void invalidate(Layer layer) { ENTITIES.remove(layer); }

    public static void tick() {
        SCENES.values().removeIf(running -> {
            running.ticks++;
            return running.scene.layers.stream().noneMatch(layer -> alive(layer, running.ticks));
        });
    }

    public static void clear() {
        SCENES.clear();
        ENTITIES.clear();
    }

    public static void render(GuiGraphics graphics) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null) return;
        for (Running running : SCENES.values()) {
            if (running.scene.hide && client.options.hideGui) continue;
            renderScene(graphics, running.scene, running.ticks, 0, 0, graphics.guiWidth(), graphics.guiHeight());
        }
    }

    static void renderScene(GuiGraphics graphics, HudScene scene, int ticks, int left, int top, int width, int height) {
        for (Layer layer : scene.layers) {
            if (!alive(layer, ticks)) continue;
            float x;
            float y;
            float unit;
            if (layer.ortho) {
                unit = 1;
                x = left + width * layer.anchorX + layer.translate[0];
                y = top + height * (1 - layer.anchorY) - layer.translate[1];
            } else {
                float depth = 2 - layer.translate[2];
                if (depth <= 0.05F) continue;
                unit = (float) (height / (2 * Math.tan(Math.toRadians(scene.fov / 2)) * depth));
                x = left + width / 2F + layer.translate[0] * unit;
                y = top + height / 2F - (layer.translate[1] - 1) * unit;
            }
            if (!layer.text.isBlank()) {
                var font = Minecraft.getInstance().font;
                float scale = Math.clamp(layer.scale[0], 0.1F, 16F);
                graphics.pose().pushPose();
                graphics.pose().translate(x, y, 0);
                graphics.pose().scale(scale, scale, 1);
                graphics.drawString(font, layer.text, 0, 0, 0xFF000000 | layer.color);
                graphics.pose().popPose();
            }
            LivingEntity entity = entity(layer);
            if (entity != null) {
                float amount = Math.clamp(layer.scale[0] * unit * (layer.ortho ? 20 : 1), 0.1F, 512F);
                Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI)
                        .rotateXYZ((float) Math.toRadians(layer.rotate[0]), (float) Math.toRadians(layer.rotate[1]),
                                (float) Math.toRadians(layer.rotate[2]));
                InventoryScreen.renderEntityInInventory(graphics, x, y, amount, new Vector3f(), rotation, null, entity);
            }
        }
    }

    private static boolean alive(Layer layer, int ticks) { return layer.expire == 0 || ticks < layer.expire; }

    private static LivingEntity entity(Layer layer) {
        if (layer.entityId().isBlank()) return null;
        var level = Minecraft.getInstance().level;
        LivingEntity cached = ENTITIES.get(layer);
        if (cached != null && cached.level() == level) return cached;
        ResourceLocation id = ResourceLocation.tryParse(layer.entityId());
        if (id == null || level == null) return null;
        var type = BuiltInRegistries.ENTITY_TYPE.getOptional(id);
        if (type.isEmpty() || !(type.get().create(level) instanceof LivingEntity entity)) return null;
        if (layer.morph.contains("EntityNbt")) {
            try {
                entity.load(layer.morph.getCompound("EntityNbt"));
            } catch (RuntimeException ignored) {
                return null;
            }
        }
        ENTITIES.put(layer, entity);
        return entity;
    }

    private static final class Running {
        final HudScene scene;
        int ticks;
        Running(HudScene scene) { this.scene = scene; }
    }
}

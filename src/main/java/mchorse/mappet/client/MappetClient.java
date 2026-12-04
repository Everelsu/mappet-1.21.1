package mchorse.mappet.client;

import com.mojang.blaze3d.platform.InputConstants;
import mchorse.mappet.Mappet;
import mchorse.mappet.MappetRegistries;
import mchorse.mappet.client.gui.ClientHudOverlay;
import mchorse.mappet.client.renders.ConditionModelBlockEntityRenderer;
import mchorse.mappet.client.renders.NpcEntityRenderer;
import mchorse.mappet.network.MappetNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Client-side registrations for Mappet (NPC & ConditionModel renderers, HUD overlay, Dashboard & Quests keybinds).
 */
@EventBusSubscriber(modid = Mappet.MOD_ID, value = Dist.CLIENT)
public class MappetClient {
    public static final KeyMapping OPEN_DASHBOARD = new KeyMapping(
            "key.mappet.dashboard",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_0,
            "key.mappet.category"
    );

    public static final KeyMapping OPEN_QUESTS = new KeyMapping(
            "key.mappet.quests",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_J,
            "key.mappet.category"
    );

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(MappetRegistries.NPC_ENTITY.get(), NpcEntityRenderer::new);
        event.registerBlockEntityRenderer(MappetRegistries.CONDITION_MODEL_BE.get(), ConditionModelBlockEntityRenderer::new);
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(OPEN_DASHBOARD);
        event.register(OPEN_QUESTS);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (Minecraft.getInstance().player == null) {
            return;
        }
        while (OPEN_DASHBOARD.consumeClick()) {
            PacketDistributor.sendToServer(new MappetNetwork.RequestDashboardPayload());
        }
        while (OPEN_QUESTS.consumeClick()) {
            PacketDistributor.sendToServer(new MappetNetwork.RequestQuestsPayload());
        }
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        ClientHudOverlay.render(event.getGuiGraphics());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientHudOverlay.clear();
    }
}

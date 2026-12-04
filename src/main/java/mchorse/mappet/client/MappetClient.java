package mchorse.mappet.client;

import com.mojang.blaze3d.platform.InputConstants;
import mchorse.mappet.Mappet;
import mchorse.mappet.MappetRegistries;
import mchorse.mappet.client.renders.NpcEntityRenderer;
import mchorse.mappet.network.MappetNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Client-side registrations for Mappet (NPC renderer + Dashboard keybind).
 */
public class MappetClient {
    public static final KeyMapping OPEN_DASHBOARD = new KeyMapping(
            "key.mappet.dashboard",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_0,
            "key.mappet.category"
    );

    @EventBusSubscriber(modid = Mappet.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ModBusEvents {
        @SubscribeEvent
        public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(MappetRegistries.NPC_ENTITY.get(), NpcEntityRenderer::new);
        }

        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(OPEN_DASHBOARD);
        }
    }

    @EventBusSubscriber(modid = Mappet.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
    public static class GameBusEvents {
        @SubscribeEvent
        public static void onClientTick(ClientTickEvent.Post event) {
            while (OPEN_DASHBOARD.consumeClick()) {
                if (Minecraft.getInstance().player != null) {
                    PacketDistributor.sendToServer(new MappetNetwork.RequestDashboardPayload());
                }
            }
        }
    }
}

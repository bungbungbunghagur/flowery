package com.burge.flowery.client;

import com.burge.flowery.FloweryMod;
import com.burge.flowery.network.VoiceModePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The Serious Talking key. It swaps the normal talking sounds for the serious one and back, and
 * tells the server which one to play, so the choice also holds on a multiplayer server.
 */
@EventBusSubscriber(modid = FloweryMod.MODID, value = Dist.CLIENT)
public final class FloweryVoiceMode {
    private FloweryVoiceMode() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (FloweryKeyMappings.SERIOUS_VOICE.consumeClick()) {
            boolean serious = !FloweryConfig.VOICEBLIPS_SERIOUS.get();
            FloweryConfig.VOICEBLIPS_SERIOUS.set(serious);
            FloweryConfigSaver.markDirty();
            FloweryConfigSaver.saveNow();
            send();

            if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.displayClientMessage(
                        Component.literal("Talking sound: " + (serious ? "Serious" : "Normal")), true);
            }
        }
    }

    /** The server starts each session knowing nothing, so the choice is sent on the way in. */
    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn event) {
        send();
    }

    @SubscribeEvent
    public static void onRespawn(ClientPlayerNetworkEvent.Clone event) {
        send();
    }

    private static void send() {
        PacketDistributor.sendToServer(new VoiceModePayload(FloweryConfig.VOICEBLIPS_SERIOUS.get()));
    }
}

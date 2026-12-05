package com.burge.flowery.client;

import com.burge.flowery.FloweryMod;
import com.burge.flowery.network.AbilityPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = FloweryMod.MODID, value = Dist.CLIENT)
public final class FloweryKeyInput {
    /** How quickly the jump key has to be tapped twice to count as a double tap. */
    private static final int DOUBLE_TAP_TICKS = 7;
    private static final int NEVER = -1000;

    private static int lastJumpTap = NEVER;
    /** Whether the jump key was already held down the last tick, so repeats are not counted. */
    private static boolean jumpHeld;

    private FloweryKeyInput() {
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        while (FloweryKeyMappings.JARONA.consumeClick()) {
            send(AbilityPayload.JARONA);
        }
        while (FloweryKeyMappings.JA_KIDDING.consumeClick()) {
            send(AbilityPayload.JA_KIDDING);
        }
        while (FloweryKeyMappings.MYSTERIOUS_WIND.consumeClick()) {
            send(AbilityPayload.MYSTERIOUS_WIND);
        }
        while (FloweryKeyMappings.FAST_RUN.consumeClick()) {
            send(AbilityPayload.FAST_RUN);
        }
        while (FloweryKeyMappings.JA_PUMMEL.consumeClick()) {
            send(AbilityPayload.JA_PUMMEL);
        }
        while (FloweryKeyMappings.OMEGA.consumeClick()) {
            send(AbilityPayload.OMEGA);
        }
        while (FloweryKeyMappings.PRISM_BLOW.consumeClick()) {
            send(AbilityPayload.PRISM_BLOW);
        }
        while (FloweryKeyMappings.PLATFORMS.consumeClick()) {
            send(AbilityPayload.PLATFORMS);
        }

        tickDoubleJump();
    }

    /** Flying is turned on and off by tapping jump twice, the way the double jump always worked. */
    private static void tickDoubleJump() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.screen != null) {
            lastJumpTap = NEVER;
            jumpHeld = minecraft.options.keyJump.isDown();
            return;
        }

        // Only a fresh press counts as a tap. Consuming queued clicks would also pick up the key
        // repeat Minecraft queues while jump is held, so holding jump in the air would toggle
        // flight on and off over and over instead of just climbing.
        boolean down = minecraft.options.keyJump.isDown();
        boolean tapped = down && !jumpHeld;
        jumpHeld = down;
        if (!tapped) {
            return;
        }

        int now = minecraft.player.tickCount;
        if (now - lastJumpTap <= DOUBLE_TAP_TICKS) {
            lastJumpTap = NEVER;
            send(AbilityPayload.FLY);
        } else {
            lastJumpTap = now;
        }
    }

    private static void send(int action) {
        PacketDistributor.sendToServer(new AbilityPayload(action));
    }
}

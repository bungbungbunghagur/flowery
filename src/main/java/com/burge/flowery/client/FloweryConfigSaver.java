package com.burge.flowery.client;

import com.burge.flowery.FloweryMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Writes Flowery's settings to disk. Changing a slider only marks the config dirty, and it is
 * saved a moment later, when a screen closes, or when the world is left, so the volume and the
 * voiceclip toggle still hold after the game is closed.
 */
@EventBusSubscriber(modid = FloweryMod.MODID, value = Dist.CLIENT)
public final class FloweryConfigSaver {
    /** Ticks to wait after the last change before writing, so dragging a slider writes once. */
    private static final int DELAY = 20;

    private static boolean dirty;
    private static int ticks;

    private FloweryConfigSaver() {
    }

    public static void markDirty() {
        dirty = true;
        ticks = 0;
    }

    /** Writes the config now if anything changed. */
    public static void saveNow() {
        if (!dirty) {
            return;
        }
        dirty = false;
        try {
            FloweryConfig.SPEC.save();
        } catch (IllegalStateException configNotLoaded) {
            // Nothing to write before the config is read.
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (dirty && ++ticks >= DELAY) {
            saveNow();
        }
    }

    @SubscribeEvent
    public static void onScreenClosing(ScreenEvent.Closing event) {
        saveNow();
    }

    @SubscribeEvent
    public static void onLeavingWorld(ClientPlayerNetworkEvent.LoggingOut event) {
        saveNow();
    }
}

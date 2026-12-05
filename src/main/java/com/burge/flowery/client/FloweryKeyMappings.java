package com.burge.flowery.client;

import com.burge.flowery.FloweryMod;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = FloweryMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FloweryKeyMappings {
    private static final String CATEGORY = "key.categories.flowery";

    public static final KeyMapping JARONA = new KeyMapping("key.flowery.jarona",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    public static final KeyMapping JA_KIDDING = new KeyMapping("key.flowery.ja_kidding",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_Z, CATEGORY);
    public static final KeyMapping MYSTERIOUS_WIND = new KeyMapping("key.flowery.mysterious_wind",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_G, CATEGORY);
    public static final KeyMapping FAST_RUN = new KeyMapping("key.flowery.fast_run",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_V, CATEGORY);
    public static final KeyMapping JA_PUMMEL = new KeyMapping("key.flowery.ja_pummel",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_X, CATEGORY);
    public static final KeyMapping OMEGA = new KeyMapping("key.flowery.omega",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, CATEGORY);
    public static final KeyMapping PRISM_BLOW = new KeyMapping("key.flowery.prism_blow",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_C, CATEGORY);
    public static final KeyMapping SERIOUS_VOICE = new KeyMapping("key.flowery.serious_voice",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);
    public static final KeyMapping PLATFORMS = new KeyMapping("key.flowery.platforms",
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, CATEGORY);

    private FloweryKeyMappings() {
    }

    @SubscribeEvent
    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(JARONA);
        event.register(JA_KIDDING);
        event.register(MYSTERIOUS_WIND);
        event.register(FAST_RUN);
        event.register(JA_PUMMEL);
        event.register(OMEGA);
        event.register(PRISM_BLOW);
        event.register(SERIOUS_VOICE);
        event.register(PLATFORMS);
    }
}

package com.burge.flowery.client;

import com.burge.flowery.FloweryMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Flowery's hunger bar does nothing, so it is not drawn. */
@EventBusSubscriber(modid = FloweryMod.MODID, value = Dist.CLIENT)
public final class FloweryHud {
    private FloweryHud() {
    }

    @SubscribeEvent
    public static void onRenderGuiLayer(RenderGuiLayerEvent.Pre event) {
        if (VanillaGuiLayers.FOOD_LEVEL.equals(event.getName())) {
            event.setCanceled(true);
        }
    }
}

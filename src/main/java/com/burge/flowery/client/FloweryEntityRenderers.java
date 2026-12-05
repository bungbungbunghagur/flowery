package com.burge.flowery.client;

import com.burge.flowery.FloweryMod;
import com.burge.flowery.registry.ModEntities;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws Prism Blow's leaves as the item they are, the same way a thrown snowball is drawn. */
@EventBusSubscriber(modid = FloweryMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FloweryEntityRenderers {
    private FloweryEntityRenderers() {
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.PRISM_LEAF.get(), ThrownItemRenderer::new);
    }
}

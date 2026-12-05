package com.burge.flowery.client;

import com.burge.flowery.FloweryMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Puts Flowery's own menu behind the Config button in the mod list. It is done from a client-only
 * event because the config screen factory mentions {@code Screen}, which a dedicated server has no
 * business loading.
 */
@EventBusSubscriber(modid = FloweryMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FloweryConfigScreens {
    private FloweryConfigScreens() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        ModList.get().getModContainerById(FloweryMod.MODID).ifPresent(container ->
                container.registerExtensionPoint(IConfigScreenFactory.class,
                        (mod, parent) -> new FloweryConfigScreen(parent)));
    }
}

package com.burge.flowery;

import com.burge.flowery.client.FloweryConfig;
import com.burge.flowery.registry.ModBlocks;
import com.burge.flowery.registry.ModEntities;
import com.burge.flowery.registry.ModSounds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

@Mod(FloweryMod.MODID)
public final class FloweryMod {
    public static final String MODID = "flowery";

    public FloweryMod(IEventBus modEventBus, ModContainer modContainer) {
        ModSounds.SOUNDS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        modContainer.registerConfig(ModConfig.Type.CLIENT, FloweryConfig.SPEC);
    }
}

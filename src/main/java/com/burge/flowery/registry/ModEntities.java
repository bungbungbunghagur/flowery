package com.burge.flowery.registry;

import com.burge.flowery.FloweryMod;
import com.burge.flowery.entity.PrismLeaf;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    private ModEntities() {
    }

    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, FloweryMod.MODID);

    /** The leaf Prism Blow throws. */
    public static final DeferredHolder<EntityType<?>, EntityType<PrismLeaf>> PRISM_LEAF =
            ENTITIES.register("prism_leaf", () -> EntityType.Builder
                    .<PrismLeaf>of(PrismLeaf::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F)
                    .clientTrackingRange(6)
                    .updateInterval(1)
                    .build("prism_leaf"));
}

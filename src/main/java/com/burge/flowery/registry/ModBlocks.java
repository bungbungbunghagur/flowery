package com.burge.flowery.registry;

import com.burge.flowery.FloweryMod;
import com.burge.flowery.block.FlowerPlatformBlock;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    private ModBlocks() {
    }

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(Registries.BLOCK, FloweryMod.MODID);

    /** Sits in the air under a Fast Run player and disappears a few seconds later. */
    public static final DeferredHolder<Block, Block> FLOWER_PLATFORM = BLOCKS.register("flower_platform",
            () -> new FlowerPlatformBlock(BlockBehaviour.Properties.of()
                    .noOcclusion()
                    .noLootTable()
                    .strength(-1.0F, 3600000.0F)
                    .sound(SoundType.GRASS)));
}

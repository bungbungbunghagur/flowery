package com.burge.flowery.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A fake sunflower slab the player can stand on until it withers. It is two blocks wide and the
 * upper half of its cell, so its flat top sits exactly on a block boundary and it reaches half a
 * block past its own cell on every side, leaving plenty of floor to run onto.
 */
public class FlowerPlatformBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(-8.0, 8.0, -8.0, 24.0, 16.0, 24.0);

    public FlowerPlatformBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}

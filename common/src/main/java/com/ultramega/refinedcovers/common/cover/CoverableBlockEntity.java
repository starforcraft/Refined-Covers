package com.ultramega.refinedcovers.common.cover;

import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public interface CoverableBlockEntity {
    Covers refinedcovers$getCovers();

    void refinedcovers$setCovers(Covers covers);

    /**
     * Called after loading data that was saved before the block was mirrored and rotated.
     * This can happen during world generation on another thread, so it must not access the level.
     * NeoForge calls this by itself, as its block entities already have a method with this name.
     */
    void applyStructureRotation(Mirror mirror, Rotation rotation);

    VoxelShape refinedcovers$addCoversTo(BlockState state, VoxelShape shape);
}

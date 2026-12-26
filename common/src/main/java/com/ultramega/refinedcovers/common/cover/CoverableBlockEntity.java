package com.ultramega.refinedcovers.common.cover;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

public interface CoverableBlockEntity {
    Covers refinedcovers$getCovers();

    void refinedcovers$setCovers(Covers covers);

    VoxelShape refinedcovers$addCoversTo(BlockState state, VoxelShape shape);
}

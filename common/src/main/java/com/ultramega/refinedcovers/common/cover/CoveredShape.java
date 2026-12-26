package com.ultramega.refinedcovers.common.cover;

import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The last calculated shape of a block with covers. The block shape can be requested from any thread, so everything that belongs together has to be published in one go.
 *
 * @param shape  the shape without covers
 * @param covers the covers
 * @param result the shape with covers
 */
public record CoveredShape(VoxelShape shape, Covers covers, VoxelShape result) {
}

package com.ultramega.refinedcovers.common.cover;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.jspecify.annotations.Nullable;

/**
 * Decides what another block sees when it looks at a block with covers. Connected textures use this to find out which blocks they can connect to.
 */
public final class CoverAppearance {
    private CoverAppearance() {
    }

    /**
     * @param covers   the covers of the block
     * @param pos      the position of the block
     * @param side     the side of the block that is looked at
     * @param observer the position of the block that is looking, if there is one
     * @return the cover that is seen, or null if the block itself is seen
     */
    @Nullable
    public static Cover getVisibleCover(final Covers covers,
                                        final BlockPos pos,
                                        final Direction side,
                                        @Nullable final BlockPos observer) {
        if (observer == null) {
            return covers.get(side);
        }
        if (observer.equals(pos)) {
            // The covers are not part of what the block itself looks like
            return null;
        }
        final int distance = getDistance(pos, observer, side);
        if (distance == 0) {
            return covers.get(side);
        }
        // The observer isn't next to the cover, but in front of it: the block can still be seen through a hole
        final Cover cover = covers.get(distance > 0 ? side : side.getOpposite());
        return cover != null && cover.isSolid() ? cover : null;
    }

    public static int getDistance(final BlockPos from, final BlockPos to, final Direction direction) {
        return (to.getX() - from.getX()) * direction.getStepX()
            + (to.getY() - from.getY()) * direction.getStepY()
            + (to.getZ() - from.getZ()) * direction.getStepZ();
    }
}

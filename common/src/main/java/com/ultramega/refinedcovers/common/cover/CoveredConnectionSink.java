package com.ultramega.refinedcovers.common.cover;

import com.refinedmods.refinedstorage.common.api.support.network.ConnectionSink;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * Leaves out the connections that go through a closed side.
 */
public record CoveredConnectionSink(ConnectionSink delegate, BlockPos pos, Covers covers) implements ConnectionSink {
    @Override
    public void tryConnect(final GlobalPos targetPos, @Nullable final Class<? extends Block> allowedBlockType) {
        this.delegate.tryConnect(targetPos, allowedBlockType);
    }

    @Override
    public void tryConnectInSameDimension(final BlockPos targetPos,
                                          final Direction incomingDirection,
                                          @Nullable final Class<? extends Block> allowedBlockType) {
        final Direction side = incomingDirection.getOpposite();
        if (this.covers.isBlocked(side) && this.pos.relative(side).equals(targetPos)) {
            return;
        }
        this.delegate.tryConnectInSameDimension(targetPos, incomingDirection, allowedBlockType);
    }
}

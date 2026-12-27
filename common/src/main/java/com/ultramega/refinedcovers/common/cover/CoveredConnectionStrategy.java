package com.ultramega.refinedcovers.common.cover;

import com.refinedmods.refinedstorage.common.api.support.network.ConnectionSink;
import com.refinedmods.refinedstorage.common.support.network.ColoredConnectionStrategy;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The connection strategy of Refined Storage, but nothing can connect through a closed side.
 */
public final class CoveredConnectionStrategy extends ColoredConnectionStrategy {
    private final CoverableBlockEntity blockEntity;

    public CoveredConnectionStrategy(final Supplier<BlockState> blockStateProvider,
                                     final BlockPos origin,
                                     final CoverableBlockEntity blockEntity) {
        super(blockStateProvider, origin);
        this.blockEntity = blockEntity;
    }

    @Override
    public void addOutgoingConnections(final ConnectionSink sink) {
        final Covers covers = this.blockEntity.refinedcovers$getCovers();
        super.addOutgoingConnections(covers.isAnyBlocked() ? new CoveredConnectionSink(sink, this.origin, covers) : sink);
    }

    @Override
    public boolean canAcceptIncomingConnection(final Direction incomingDirection, final BlockState connectingState) {
        return !this.blockEntity.refinedcovers$getCovers().isBlocked(incomingDirection)
            && super.canAcceptIncomingConnection(incomingDirection, connectingState);
    }
}

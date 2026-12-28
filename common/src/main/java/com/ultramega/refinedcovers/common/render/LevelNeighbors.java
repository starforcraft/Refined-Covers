package com.ultramega.refinedcovers.common.render;

import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.Covers;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

final class LevelNeighbors implements CoverGeometry.Neighbors {
    private static final Direction[] SIDES = Direction.values();

    private final BlockAndTintGetter level;
    private final BlockPos pos;
    // The covers of a neighbor can be needed multiple times, but only have to be looked up once
    private final @Nullable Covers[] covers = new @Nullable Covers[SIDES.length];

    LevelNeighbors(final BlockAndTintGetter level, final BlockPos pos) {
        this.level = level;
        this.pos = pos;
    }

    @Override
    public BlockState getState(final Direction side) {
        return this.level.getBlockState(this.pos.relative(side));
    }

    @Override
    public Covers getCovers(final Direction side) {
        final Covers cached = this.covers[side.ordinal()];
        if (cached != null) {
            return cached;
        }
        final Covers result = CoverManager.getCovers(this.level, this.pos.relative(side));
        this.covers[side.ordinal()] = result;
        return result;
    }
}

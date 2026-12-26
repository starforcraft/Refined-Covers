package com.ultramega.refinedcovers.fabric.render;

import com.ultramega.refinedcovers.common.cover.Covers;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.jspecify.annotations.Nullable;

/**
 * Adds the covers to the render data of Refined Storage.
 */
public record CoveredRenderData(@Nullable Object original, Covers covers) {
    public static Covers getCovers(final BlockGetter level, final BlockPos pos) {
        return level.getBlockEntityRenderData(pos) instanceof CoveredRenderData data ? data.covers() : Covers.EMPTY;
    }

    @Nullable
    public static Object unwrap(@Nullable final Object renderData) {
        return renderData instanceof CoveredRenderData data ? data.original() : renderData;
    }
}

package com.ultramega.refinedcovers.fabric.render;

import com.ultramega.refinedcovers.common.render.AbstractCoverView;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

final class FabricCoverView extends AbstractCoverView {
    FabricCoverView(final BlockAndTintGetter level,
                    final BlockPos coverPos,
                    final Direction side,
                    final BlockState coverState) {
        super(level, coverPos, side, coverState);
    }

    // The covers that matter are already part of the block states, all other ones have to stay hidden
    @Override
    @Nullable
    public Object getBlockEntityRenderData(final BlockPos pos) {
        return this.isOriginal(pos) ? CoveredRenderData.unwrap(this.level.getBlockEntityRenderData(pos)) : null;
    }

    @Override
    public boolean hasBiomes() {
        return this.level.hasBiomes();
    }

    @Override
    public Holder<Biome> getBiomeFabric(final BlockPos pos) {
        return this.level.getBiomeFabric(pos);
    }
}

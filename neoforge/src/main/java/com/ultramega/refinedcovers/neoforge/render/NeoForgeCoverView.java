package com.ultramega.refinedcovers.neoforge.render;

import com.ultramega.refinedcovers.common.render.AbstractCoverView;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.world.AuxiliaryLightManager;
import net.neoforged.neoforge.model.data.ModelData;
import org.jspecify.annotations.Nullable;

final class NeoForgeCoverView extends AbstractCoverView {
    NeoForgeCoverView(final BlockAndTintGetter level,
                      final BlockPos coverPos,
                      final Direction side,
                      final BlockState coverState) {
        super(level, coverPos, side, coverState);
    }

    @Override
    public ModelData getModelData(final BlockPos pos) {
        if (!this.isOriginal(pos)) {
            return ModelData.EMPTY;
        }
        // The covers that matter are already part of the block states, all other ones have to stay hidden
        final ModelData modelData = this.level.getModelData(pos);
        return modelData.has(CoverModelProperties.COVERS) ? ModelData.EMPTY : modelData;
    }

    @Override
    @Nullable
    public AuxiliaryLightManager getAuxLightManager(final ChunkPos pos) {
        return this.level.getAuxLightManager(pos);
    }
}

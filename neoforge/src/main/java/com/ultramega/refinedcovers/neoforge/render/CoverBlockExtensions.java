package com.ultramega.refinedcovers.neoforge.render;

import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.common.render.CoverTints;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.extensions.common.IClientBlockExtensions;

public final class CoverBlockExtensions implements IClientBlockExtensions {
    @Override
    public void collectDynamicTintValues(final BlockState state,
                                         final BlockAndTintGetter level,
                                         final BlockPos pos,
                                         final IntList tintValues) {
        final Covers covers = CoverManager.getCovers(level, pos);
        if (!covers.isEmpty()) {
            CoverTints.collectColors(covers, level, pos, tintValues);
        }
    }
}

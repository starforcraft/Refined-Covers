package com.ultramega.refinedcovers.fabric.mixin;

import com.ultramega.refinedcovers.common.cover.Cover;
import com.ultramega.refinedcovers.common.cover.CoverAppearance;
import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.fabric.render.CoveredRenderData;

import com.refinedmods.refinedstorage.common.networking.CableBlock;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalCableBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

@Mixin({CableBlock.class, AbstractDirectionalCableBlock.class})
public abstract class CableLikeBlockAppearanceMixin extends Block {
    protected CableLikeBlockAppearanceMixin(final Properties properties) {
        super(properties);
    }

    @Override
    public BlockState getAppearance(final BlockState state,
                                    final BlockAndLightGetter level,
                                    final BlockPos pos,
                                    final Direction side,
                                    @Nullable final BlockState queryState,
                                    @Nullable final BlockPos queryPos) {
        // On the client, this is called while building a chunk mesh. The server has no render data.
        final Covers covers = level instanceof ServerLevel
            ? CoverManager.getCovers(level, pos)
            : CoveredRenderData.getCovers(level, pos);
        final Cover cover = CoverAppearance.getVisibleCover(covers, pos, side, queryPos);
        return cover == null ? super.getAppearance(state, level, pos, side, queryState, queryPos) : cover.state();
    }
}

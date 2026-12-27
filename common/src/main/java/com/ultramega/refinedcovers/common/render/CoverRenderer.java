package com.ultramega.refinedcovers.common.render;

import com.ultramega.refinedcovers.common.cover.Cover;
import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.CoverShapes;
import com.ultramega.refinedcovers.common.cover.Covers;

import java.util.function.Consumer;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public final class CoverRenderer {
    private static final Direction[] SIDES = Direction.values();

    private CoverRenderer() {
    }

    /**
     * Adds the covers to the model of a block. This is called while building a chunk mesh.
     */
    public static void collectParts(final BlockAndTintGetter level,
                                    final BlockPos pos,
                                    final BlockState state,
                                    final Consumer<BlockStateModelPart> consumer) {
        final Covers covers = CoverManager.getCovers(level, pos);
        if (covers.isEmpty()) {
            return;
        }
        final CoverGeometry.Neighbors neighbors = new LevelNeighbors(level, pos);
        for (final Direction side : SIDES) {
            final Cover cover = covers.get(side);
            if (cover == null) {
                continue;
            }
            final CoverGeometry geometry = CoverGeometry.create(
                side,
                cover,
                cover.isSolid() ? 0 : CoverShapes.getHoleBorder(state, side),
                covers,
                neighbors
            );
            consumer.accept(CoverModels.get(cover.state(), level, pos, side).getPart(geometry));
        }
    }

    /**
     * The breaking animation doesn't tell the model which block is being broken, so the covers would be missing.
     */
    public static BlockStateModel getBreakingModel(final BlockStateModel model,
                                                   final BlockAndTintGetter level,
                                                   final BlockPos pos,
                                                   final BlockState state) {
        return CoverManager.getCovers(level, pos).isEmpty()
            ? model
            : CoverModels.getAccess().withContext(model, level, pos, state);
    }

    private static final class LevelNeighbors implements CoverGeometry.Neighbors {
        private final BlockAndTintGetter level;
        private final BlockPos pos;
        // The covers of a neighbor can be needed multiple times, but only have to be looked up once
        private final @Nullable Covers[] covers = new @Nullable Covers[SIDES.length];

        private LevelNeighbors(final BlockAndTintGetter level, final BlockPos pos) {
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
}

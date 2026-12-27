package com.ultramega.refinedcovers.common.render;

import com.ultramega.refinedcovers.common.cover.Cover;
import com.ultramega.refinedcovers.common.cover.CoverAppearance;
import com.ultramega.refinedcovers.common.cover.CoverManager;

import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import org.jspecify.annotations.Nullable;

/**
 * The level, the way the model of a cover should see it. This is what makes connected textures work: other covers on the same side look like the block they are made of,
 * so the model connects to them, just like it connects to the real blocks that are next to the cover.
 *
 * <p>There is never anything directly in front of the cover or behind it. Otherwise, the model could leave out faces
 * that can be seen, as it doesn't know how thin the cover is.
 */
public abstract class AbstractCoverView implements BlockAndTintGetter {
    // The cover itself, and one block in every direction
    private static final int SIZE = 3;

    protected final BlockAndTintGetter level;

    private final BlockPos coverPos;
    private final Direction side;
    private final BlockState coverState;
    // The models need the same few blocks again and again. Most models don't need any, so this is only created on demand
    private @Nullable BlockState @Nullable [] nearbyStates;

    protected AbstractCoverView(final BlockAndTintGetter level,
                                final BlockPos coverPos,
                                final Direction side,
                                final BlockState coverState) {
        this.level = level;
        this.coverPos = coverPos;
        this.side = side;
        this.coverState = coverState;
    }

    @Override
    public BlockState getBlockState(final BlockPos pos) {
        final int x = pos.getX() - this.coverPos.getX() + 1;
        final int y = pos.getY() - this.coverPos.getY() + 1;
        final int z = pos.getZ() - this.coverPos.getZ() + 1;
        if (x < 0 || x >= SIZE || y < 0 || y >= SIZE || z < 0 || z >= SIZE) {
            return this.findBlockState(pos);
        }
        if (this.nearbyStates == null) {
            this.nearbyStates = new @Nullable BlockState[SIZE * SIZE * SIZE];
        }
        final int index = (x * SIZE + y) * SIZE + z;
        final BlockState nearbyState = this.nearbyStates[index];
        if (nearbyState != null) {
            return nearbyState;
        }
        final BlockState state = this.findBlockState(pos);
        this.nearbyStates[index] = state;
        return state;
    }

    private BlockState findBlockState(final BlockPos pos) {
        if (pos.equals(this.coverPos)) {
            return this.coverState;
        }
        final int distance = CoverAppearance.getDistance(this.coverPos, pos, this.side);
        if (distance < 0 || distance > 0 && distance == pos.distManhattan(this.coverPos)) {
            return Blocks.AIR.defaultBlockState();
        }
        final Cover cover = CoverAppearance.getVisibleCover(
            CoverManager.getCovers(this.level, pos),
            pos,
            this.side,
            this.coverPos
        );
        return cover == null ? this.level.getBlockState(pos) : cover.state();
    }

    protected final boolean isOriginal(final BlockPos pos) {
        return this.getBlockState(pos) == this.level.getBlockState(pos);
    }

    @Override
    public FluidState getFluidState(final BlockPos pos) {
        return this.getBlockState(pos).getFluidState();
    }

    @Override
    @Nullable
    public BlockEntity getBlockEntity(final BlockPos pos) {
        if (!this.isOriginal(pos)) {
            return null;
        }
        // The covers that matter are already part of the block states, all other ones have to stay hidden
        final BlockEntity blockEntity = this.level.getBlockEntity(pos);
        return blockEntity instanceof AbstractCableLikeBlockEntity<?> cable && !CoverManager.getCovers(cable).isEmpty()
            ? null
            : blockEntity;
    }

    @Override
    public CardinalLighting cardinalLighting() {
        return this.level.cardinalLighting();
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return this.level.getLightEngine();
    }

    @Override
    public int getBlockTint(final BlockPos pos, final ColorResolver color) {
        return this.level.getBlockTint(pos, color);
    }

    @Override
    public int getHeight() {
        return this.level.getHeight();
    }

    @Override
    public int getMinY() {
        return this.level.getMinY();
    }
}

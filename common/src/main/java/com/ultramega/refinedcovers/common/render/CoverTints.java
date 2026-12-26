package com.ultramega.refinedcovers.common.render;

import com.ultramega.refinedcovers.common.cover.Cover;
import com.ultramega.refinedcovers.common.cover.Covers;

import java.util.List;

import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Colors the covers of blocks like grass and leaves. As every side can have another block, every side has its own range of tint indices.
 */
public final class CoverTints {
    static final int TINTS_PER_SIDE = 8;

    private static final int NO_TINT = -1;
    private static final Direction[] SIDES = Direction.values();

    private CoverTints() {
    }

    static int getOffset(final Direction side) {
        return side.ordinal() * TINTS_PER_SIDE;
    }

    public static int getColor(final Covers covers,
                               final int tintIndex,
                               final BlockAndTintGetter level,
                               final BlockPos pos) {
        final int side = tintIndex / TINTS_PER_SIDE;
        if (tintIndex < 0 || side >= SIDES.length) {
            return NO_TINT;
        }
        final Cover cover = covers.get(SIDES[side]);
        if (cover == null) {
            return NO_TINT;
        }
        final List<BlockTintSource> sources = getSources(cover.state());
        final int source = tintIndex % TINTS_PER_SIDE;
        return source < sources.size() ? sources.get(source).colorInWorld(cover.state(), level, pos) : NO_TINT;
    }

    public static void collectColors(final Covers covers,
                                     final BlockAndTintGetter level,
                                     final BlockPos pos,
                                     final IntList colors) {
        for (int i = 0; i < SIDES.length * TINTS_PER_SIDE; ++i) {
            colors.add(getColor(covers, i, level, pos));
        }
    }

    static List<BlockTintSource> getSources(final BlockState state) {
        return Minecraft.getInstance().getBlockColors().getTintSources(state);
    }
}

package com.ultramega.refinedcovers.common.render;

import com.ultramega.refinedcovers.common.cover.Cover;
import com.ultramega.refinedcovers.common.cover.CoverShapes;
import com.ultramega.refinedcovers.common.cover.Covers;

import java.util.function.ToIntFunction;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Describes which parts of a cover have to be drawn.
 *
 * <p>Two covers that are next to each other overlap in the corner of the block. The corner belongs to only one of them,
 * as nothing may be drawn twice. Opaque covers always win from the other ones, otherwise the corner would be missing.
 *
 * <p>This is used as a key for the generated model, so it should only contain what makes a difference.
 *
 * @param side           the side of the block that the cover is on
 * @param holeBorder     the size of the border around the hole in pixels, or 0 if there is no hole
 * @param outsideVisible whether the outside can be seen
 * @param edges          the flags of the four edges, in the order of {@link #getEdge(Direction, int)}
 */
public record CoverGeometry(Direction side, int holeBorder, boolean outsideVisible, int edges) {
    static final int EDGES = 4;

    private static final int EDGE_VISIBLE = 1;
    private static final int OUTSIDE_INSET = 2;
    private static final int INSIDE_INSET = 4;
    private static final int EDGE_INSET = 8;
    private static final int ALL_INSETS = OUTSIDE_INSET | INSIDE_INSET | EDGE_INSET;
    private static final int BITS_PER_EDGE = 4;

    /**
     * @param side the side
     * @return how a cover looks like that has nothing around it
     */
    public static CoverGeometry createDefault(final Direction side, final int holeBorder) {
        int edges = 0;
        for (int i = 0; i < EDGES; ++i) {
            edges |= EDGE_VISIBLE << (i * BITS_PER_EDGE);
        }
        return new CoverGeometry(side, holeBorder, true, edges);
    }

    /**
     * @param side       the side of the block that the cover is on
     * @param cover      the cover
     * @param holeBorder the size of the border around the hole in pixels, or 0 if there is no hole
     * @param covers     all the covers of the block
     * @param neighbors  the blocks that are next to the block
     * @return what has to be drawn
     */
    static CoverGeometry create(final Direction side,
                                final Cover cover,
                                final int holeBorder,
                                final Covers covers,
                                final Neighbors neighbors) {
        return create(side, cover, holeBorder, neighbors, edge -> getEdgeFlags(side, cover, edge, covers, neighbors));
    }

    private static CoverGeometry create(final Direction side,
                                        final Cover cover,
                                        final int holeBorder,
                                        final Neighbors neighbors,
                                        final ToIntFunction<Direction> edgeFlags) {
        int edges = 0;
        for (int i = 0; i < EDGES; ++i) {
            edges |= edgeFlags.applyAsInt(getEdge(side, i)) << (i * BITS_PER_EDGE);
        }
        return new CoverGeometry(side, holeBorder, !isOutsideHidden(side, cover, neighbors), edges);
    }

    /**
     * The covers that are already there were drawn without knowing about the new one, so all the corners belong to them.
     *
     * @param side       the side of the block that the cover would be placed on
     * @param cover      the cover that isn't placed yet
     * @param holeBorder the size of the border around the hole in pixels, or 0 if there is no hole
     * @param covers     all the covers that the block already has
     * @param neighbors  the blocks that are next to the block
     * @return what has to be drawn
     */
    static CoverGeometry createPreview(final Direction side,
                                       final Cover cover,
                                       final int holeBorder,
                                       final Covers covers,
                                       final Neighbors neighbors) {
        return create(side, cover, holeBorder, neighbors, edge ->
            covers.has(edge) ? ALL_INSETS : getOuterEdgeFlags(side, cover, edge, neighbors));
    }

    private static boolean isOutsideHidden(final Direction side, final Cover cover, final Neighbors neighbors) {
        final Cover opposite = neighbors.getCovers(side).get(side.getOpposite());
        return opposite != null && opposite.isSolid() && isHiddenBehind(cover, opposite) || isHiddenBehindBlock(cover, side, neighbors);
    }

    private static int getEdgeFlags(final Direction side,
                                    final Cover cover,
                                    final Direction edge,
                                    final Covers covers,
                                    final Neighbors neighbors) {
        final Cover adjacent = covers.get(edge);
        if (adjacent == null) {
            return getOuterEdgeFlags(side, cover, edge, neighbors);
        }
        final boolean opaque = isOpaque(cover);
        final boolean adjacentOpaque = isOpaque(adjacent);
        if (opaque && !adjacentOpaque) {
            return getOuterEdgeFlags(side, cover, edge, neighbors);
        }
        if (!opaque && adjacentOpaque) {
            return ALL_INSETS;
        }
        return INSIDE_INSET | (edge.ordinal() < side.ordinal() ? EDGE_INSET : 0);
    }

    private static int getOuterEdgeFlags(final Direction side,
                                         final Cover cover,
                                         final Direction edge,
                                         final Neighbors neighbors) {
        return isEdgeHidden(side, cover, edge, neighbors) ? 0 : EDGE_VISIBLE;
    }

    /**
     * An edge touches the block that is next to it, so it can't be seen if that block has a cover there as well.
     */
    private static boolean isEdgeHidden(final Direction side,
                                        final Cover cover,
                                        final Direction edge,
                                        final Neighbors neighbors) {
        final Covers neighborCovers = neighbors.getCovers(edge);
        final Cover sameSide = neighborCovers.get(side);
        final Cover touching = neighborCovers.get(edge.getOpposite());
        return sameSide != null && isHiddenBehind(cover, sameSide)
            || touching != null && isHiddenBehind(cover, touching)
            || isHiddenBehindBlock(cover, edge, neighbors);
    }

    private static boolean isHiddenBehind(final Cover cover, final Cover other) {
        return isOpaque(other) || cover.block() == other.block();
    }

    /**
     * There is nothing to see between two blocks of glass, so there shouldn't be anything between glass and a cover
     * either. The game already leaves out what is behind opaque blocks, but it can't do that for the other ones, as it
     * only knows about the block that the cover is on.
     */
    private static boolean isHiddenBehindBlock(final Cover cover, final Direction side, final Neighbors neighbors) {
        return !isOpaque(cover) && cover.state().skipRendering(neighbors.getState(side), side);
    }

    private static boolean isOpaque(final Cover cover) {
        return cover.state().isSolidRender();
    }

    /**
     * @param side  the side of the block that the cover is on
     * @param index the index of the edge: first the ones on the U axis and then the ones on the V axis
     * @return the direction the edge is facing
     */
    static Direction getEdge(final Direction side, final int index) {
        final Direction.Axis axis = index < EDGES / 2 ? CoverShapes.getAxisU(side) : CoverShapes.getAxisV(side);
        return Direction.fromAxisAndDirection(
            axis,
            index % 2 == 0 ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE
        );
    }

    private boolean has(final int edge, final int flag) {
        return (this.edges & (flag << (edge * BITS_PER_EDGE))) != 0;
    }

    private int getInset(final int edge, final int flag) {
        return this.has(edge, flag) ? CoverShapes.THICKNESS : 0;
    }

    boolean isEdgeVisible(final int edge) {
        return this.has(edge, EDGE_VISIBLE);
    }

    /**
     * @param edge the edge
     * @return how much of the outside isn't drawn at the given edge
     */
    int getOutsideInset(final int edge) {
        return this.getInset(edge, OUTSIDE_INSET);
    }

    /**
     * @param edge the edge
     * @return how much of the inside isn't drawn at the given edge
     */
    int getInsideInset(final int edge) {
        return this.getInset(edge, INSIDE_INSET);
    }

    /**
     * @param edge the edge
     * @return how much shorter the edges are that end at the given edge
     */
    int getEdgeInset(final int edge) {
        return this.getInset(edge, EDGE_INSET);
    }

    boolean isHollow() {
        return this.holeBorder > 0;
    }

    /**
     * The blocks that are next to a block with covers.
     */
    interface Neighbors {
        Covers getCovers(Direction side);

        BlockState getState(Direction side);
    }
}

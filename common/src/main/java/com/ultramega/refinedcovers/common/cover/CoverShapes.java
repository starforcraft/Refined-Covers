package com.ultramega.refinedcovers.common.cover;

import com.refinedmods.refinedstorage.common.support.AbstractDirectionalBlock;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalCableBlock;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * All sizes are in pixels. The position on a side is described by its depth (the distance to the outside of the block)
 * and its position on the two other axes, which are called U and V.
 */
public final class CoverShapes {
    public static final int SIZE = 16;
    public static final int THICKNESS = 2;
    public static final int CABLE_HOLE_BORDER = 6;
    public static final int HOLDER_START = 7;
    public static final int HOLDER_END = 9;
    public static final int HOLDER_DEPTH = 6;

    private static final double EPSILON = 1.0E-4;
    private static final Direction[] SIDES = Direction.values();
    private static final Map<PlateKey, VoxelShape> PLATES = new ConcurrentHashMap<>();
    private static final Map<Key, VoxelShape> CACHE = new ConcurrentHashMap<>();
    private static final Map<AbstractDirectionalCableBlock, Integer> HOLE_BORDERS = new ConcurrentHashMap<>();

    private CoverShapes() {
    }

    public static Direction.Axis getAxisU(final Direction side) {
        return side.getAxis() == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
    }

    public static Direction.Axis getAxisV(final Direction side) {
        return side.getAxis() == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y;
    }

    /**
     * Creates a box, in block units, that is relative to a side.
     *
     * @param side     the side
     * @param minDepth the lowest distance to the outside of the block
     * @param maxDepth the highest distance to the outside of the block
     * @param minU     the lowest position on the U axis
     * @param maxU     the highest position on the U axis
     * @param minV     the lowest position on the V axis
     * @param maxV     the highest position on the V axis
     * @return the box
     */
    public static AABB createBox(final Direction side,
                                 final double minDepth,
                                 final double maxDepth,
                                 final double minU,
                                 final double maxU,
                                 final double minV,
                                 final double maxV) {
        final boolean positive = side.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        final double from = positive ? SIZE - maxDepth : minDepth;
        final double to = positive ? SIZE - minDepth : maxDepth;
        return switch (side.getAxis()) {
            case X -> createBox(from, minV, minU, to, maxV, maxU);
            case Y -> createBox(minU, from, minV, maxU, to, maxV);
            case Z -> createBox(minU, minV, from, maxU, maxV, to);
        };
    }

    private static AABB createBox(final double minX,
                                  final double minY,
                                  final double minZ,
                                  final double maxX,
                                  final double maxY,
                                  final double maxZ) {
        return new AABB(minX / SIZE, minY / SIZE, minZ / SIZE, maxX / SIZE, maxY / SIZE, maxZ / SIZE);
    }

    /**
     * @param state the state of the block that is covered
     * @param side  the side that is covered
     * @return the size of the border around the hole of a hollow cover
     */
    public static int getHoleBorder(final BlockState state, final Direction side) {
        if (state.getBlock() instanceof AbstractDirectionalCableBlock block
            && AbstractDirectionalBlock.tryExtractDirection(state) == side) {
            return HOLE_BORDERS.computeIfAbsent(block, _ -> calculateHoleBorder(block.getDeviceShape(Direction.NORTH)));
        }
        return CABLE_HOLE_BORDER;
    }

    /**
     * @param state the state of the block that is covered
     * @param side  the side that is covered
     * @param cover the cover
     * @return the size of the border around the hole, or 0 if the cover has no hole
     */
    public static int getHoleBorder(final BlockState state, final Direction side, final Cover cover) {
        return cover.isSolid() ? 0 : getHoleBorder(state, side);
    }

    /**
     * Calculates how big the hole must be, so that the part of a device that touches the outside of the block fits.
     *
     * @param shape the shape of a device facing north
     * @return the size of the border around the hole
     */
    public static int calculateHoleBorder(final VoxelShape shape) {
        final VoxelShape plate = Shapes.create(createBox(Direction.NORTH, 0, THICKNESS, 0, SIZE, 0, SIZE));
        final VoxelShape front = Shapes.join(shape, plate, BooleanOp.AND);
        if (front.isEmpty()) {
            return CABLE_HOLE_BORDER;
        }
        final AABB bounds = front.bounds();
        final double border = Math.min(
            Math.min(bounds.minX, bounds.minY),
            Math.min(1 - bounds.maxX, 1 - bounds.maxY)
        );
        return Mth.clamp(Mth.floor(border * SIZE + EPSILON), THICKNESS, CABLE_HOLE_BORDER);
    }

    /**
     * Adds the covers to the shape of a block. The result is shared between all blocks that look the same.
     */
    public static VoxelShape addCovers(final BlockState state, final VoxelShape shape, final Covers covers) {
        final Direction facing = AbstractDirectionalBlock.tryExtractDirection(state);
        final int facingBorder = facing == null ? CABLE_HOLE_BORDER : getHoleBorder(state, facing);
        final Key key = new Key(shape, covers.getLayout(), facing == null ? -1 : facing.ordinal(), facingBorder);
        final VoxelShape cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        VoxelShape result = shape;
        for (final Direction side : SIDES) {
            final Cover cover = covers.get(side);
            if (cover != null) {
                result = Shapes.joinUnoptimized(
                    result,
                    getPlate(side, getHoleBorder(state, side, cover)),
                    BooleanOp.OR
                );
            }
        }
        final VoxelShape optimized = result.optimize();
        CACHE.put(key, optimized);
        return optimized;
    }

    private static VoxelShape getPlate(final Direction side, final int border) {
        return PLATES.computeIfAbsent(new PlateKey(side, border), CoverShapes::createPlate);
    }

    private static VoxelShape createPlate(final PlateKey key) {
        final Direction side = key.side;
        final VoxelShape plate = Shapes.create(createBox(side, 0, THICKNESS, 0, SIZE, 0, SIZE));
        if (key.border == 0) {
            return Shapes.or(plate, Shapes.create(createBox(
                side, THICKNESS, HOLDER_DEPTH, HOLDER_START, HOLDER_END, HOLDER_START, HOLDER_END)));
        }
        final int start = key.border;
        final int end = SIZE - key.border;
        final VoxelShape hole = Shapes.create(createBox(side, 0, THICKNESS, start, end, start, end));
        return Shapes.join(plate, hole, BooleanOp.ONLY_FIRST);
    }

    /**
     * @param cover    the cover
     * @param side     the side the cover is on
     * @param border   the size of the border around the hole, in case the cover is hollow
     * @param location the location, relative to the block
     * @return whether the location is on the cover
     */
    public static boolean isOnCover(final Cover cover, final Direction side, final int border, final Vec3 location) {
        final double position = location.get(side.getAxis()) * SIZE;
        final double depth = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? SIZE - position : position;
        final double distanceU = getDistanceToEdge(location.get(getAxisU(side)) * SIZE);
        final double distanceV = getDistanceToEdge(location.get(getAxisV(side)) * SIZE);
        if (depth <= THICKNESS + EPSILON) {
            return cover.isSolid() || Math.min(distanceU, distanceV) <= border + EPSILON;
        }
        return cover.isSolid()
            && depth < HOLDER_DEPTH - EPSILON
            && Math.min(distanceU, distanceV) >= HOLDER_START - EPSILON;
    }

    private static double getDistanceToEdge(final double position) {
        return Math.min(position, SIZE - position);
    }

    private record PlateKey(Direction side, int border) {
    }

    // Voxel shapes don't implement equals: this relies on Refined Storage always returning the same instance for the same shape.
    private record Key(VoxelShape shape, int layout, int facing, int facingBorder) {
    }
}

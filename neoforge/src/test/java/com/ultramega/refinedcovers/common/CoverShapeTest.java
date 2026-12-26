package com.ultramega.refinedcovers.common;

import com.ultramega.refinedcovers.common.cover.CoverShapes;

import com.refinedmods.refinedstorage.common.content.Blocks;
import com.refinedmods.refinedstorage.common.support.direction.DefaultDirectionType;

import java.util.Map;

import com.ultramega.cabletiers.common.CableTiers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

import static com.ultramega.refinedcovers.common.GameTestUtil.CENTER;
import static com.ultramega.refinedcovers.common.GameTestUtil.HOLLOW;
import static com.ultramega.refinedcovers.common.GameTestUtil.SOLID;
import static com.ultramega.refinedcovers.common.GameTestUtil.cable;
import static com.ultramega.refinedcovers.common.GameTestUtil.setCover;
import static com.ultramega.refinedcovers.common.GameTestUtil.setDevices;

public final class CoverShapeTest {
    private CoverShapeTest() {
    }

    @MinecraftIntegrationTest
    public static void solidCoverShouldFillWholeSide(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        for (final Direction side : Direction.values()) {
            helper.assertFalse(isFaceFull(helper, side), side + " shouldn't be full without a cover");
            setCover(helper, CENTER, side, SOLID);
            helper.assertTrue(isFaceFull(helper, side), side + " should be full");
            for (int u = 1; u < 16; u += 2) {
                for (int v = 1; v < 16; v += 2) {
                    helper.assertTrue(isDistance(clip(getShape(helper, CENTER), side, u, v), side, 0), side + " has a gap");
                }
            }
            setCover(helper, CENTER, side, null);
        }
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void hollowCoverShouldHaveHole(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        for (final Direction side : Direction.values()) {
            assertHole(helper, CENTER, side, CoverShapes.CABLE_HOLE_BORDER);
            helper.assertFalse(isFaceFull(helper, side), side + " shouldn't be full");
            setCover(helper, CENTER, side, null);
        }
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void holeShouldFitFrontOfDevice(final GameTestHelper helper) {
        final var cableTiers = com.ultramega.cabletiers.common.registry.Blocks.INSTANCE;
        final Map<Block, Integer> borders = Map.of(
            Blocks.INSTANCE.getImporter().getDefault(), 3,
            Blocks.INSTANCE.getExporter().getDefault(), 6,
            Blocks.INSTANCE.getExternalStorage().getDefault(), 3,
            Blocks.INSTANCE.getConstructor().getDefault(), 2,
            Blocks.INSTANCE.getDestructor().getDefault(), 2,
            cableTiers.getTieredImporters(CableTiers.ELITE).getDefault(), 3,
            cableTiers.getTieredExporters(CableTiers.ULTRA).getDefault(), 6,
            cableTiers.getTieredConstructors(CableTiers.MEGA).getDefault(), 2,
            cableTiers.getTieredDestructors(CableTiers.CREATIVE).getDefault(), 2
        );
        setDevices(helper).forEach((pos, state) -> {
            final Direction facing = state.getValue(DefaultDirectionType.FACE_CLICKED.getProperty());
            helper.assertValueEqual(
                CoverShapes.getHoleBorder(state, facing),
                borders.get(state.getBlock()),
                "Border around the front of " + state
            );
            assertHole(helper, pos, facing, borders.get(state.getBlock()));
            // The other sides only have to fit a cable
            assertHole(helper, pos, facing.getOpposite(), CoverShapes.CABLE_HOLE_BORDER);
        });
        helper.succeed();
    }

    // If something is hit at the outside, then it has to be exactly where the border is
    private static void assertHole(final GameTestHelper helper,
                                   final BlockPos pos,
                                   final Direction side,
                                   final int border) {
        final VoxelShape plain = getShape(helper, pos);
        setCover(helper, pos, side, HOLLOW);
        final VoxelShape shape = getShape(helper, pos);
        for (int u = 0; u < 16; ++u) {
            for (int v = 0; v < 16; ++v) {
                final boolean onBorder = Math.min(Math.min(u, v), Math.min(15 - u, 15 - v)) < border;
                final Vec3 location = getLocation(side, u + 0.5, v + 0.5, 1);
                helper.assertValueEqual(
                    CoverShapes.isOnCover(HOLLOW, side, border, location),
                    onBorder,
                    "Hit the cover on " + side + " at " + u + ", " + v
                );
                if (onBorder) {
                    helper.assertTrue(
                        isDistance(clip(shape, side, u + 0.5, v + 0.5), side, 0),
                        "The cover on " + side + " has a gap at " + u + ", " + v
                    );
                }
            }
        }
        helper.assertValueEqual(
            getHitDistance(shape, side, border + 0.5),
            getHitDistance(plain, side, border + 0.5),
            "What is behind the hole on " + side + " of " + helper.getBlockState(pos)
        );
    }

    @MinecraftIntegrationTest
    public static void shapesShouldBeShared(final GameTestHelper helper) {
        final BlockPos other = CENTER.above(2);
        helper.setBlock(CENTER, cable());
        helper.setBlock(other, cable());
        setCover(helper, CENTER, Direction.NORTH, SOLID);
        setCover(helper, CENTER, Direction.EAST, HOLLOW);
        setCover(helper, other, Direction.EAST, HOLLOW);
        setCover(helper, other, Direction.NORTH, SOLID);
        helper.assertTrue(getShape(helper, CENTER) == getShape(helper, CENTER), "The shape should be cached");
        helper.assertTrue(getShape(helper, CENTER) == getShape(helper, other), "The shape should be shared");
        helper.succeed();
    }

    private static VoxelShape getShape(final GameTestHelper helper, final BlockPos pos) {
        return helper.getBlockState(pos).getShape(helper.getLevel(), helper.absolutePos(pos));
    }

    private static boolean isFaceFull(final GameTestHelper helper, final Direction side) {
        return helper.getBlockState(CENTER).isFaceSturdy(helper.getLevel(), helper.absolutePos(CENTER), side);
    }

    private static Vec3 getLocation(final Direction side, final double u, final double v, final double depth) {
        return CoverShapes.createBox(side, depth, depth, u, u, v, v).getCenter();
    }

    @Nullable
    private static BlockHitResult clip(final VoxelShape shape,
                                       final Direction side,
                                       final double u,
                                       final double v) {
        return shape.clip(getLocation(side, u, v, -1), getLocation(side, u, v, 17), BlockPos.ZERO);
    }

    private static double getHitDistance(final VoxelShape shape, final Direction side, final double position) {
        final BlockHitResult result = clip(shape, side, position, position);
        return result == null ? -1 : result.getLocation().distanceTo(getLocation(side, position, position, -1));
    }

    private static boolean isDistance(@Nullable final BlockHitResult result, final Direction side, final double depth) {
        if (result == null) {
            return false;
        }
        final double position = result.getLocation().get(side.getAxis());
        final double actual = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 - position : position;
        return Math.abs(actual - depth) < 1.0E-5;
    }
}

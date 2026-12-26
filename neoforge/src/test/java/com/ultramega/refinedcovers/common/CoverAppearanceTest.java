package com.ultramega.refinedcovers.common;

import com.ultramega.refinedcovers.common.cover.Cover;

import com.refinedmods.refinedstorage.common.support.direction.DefaultDirectionType;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import static com.ultramega.refinedcovers.common.GameTestUtil.CENTER;
import static com.ultramega.refinedcovers.common.GameTestUtil.HOLLOW;
import static com.ultramega.refinedcovers.common.GameTestUtil.SOLID;
import static com.ultramega.refinedcovers.common.GameTestUtil.cable;
import static com.ultramega.refinedcovers.common.GameTestUtil.setCover;
import static com.ultramega.refinedcovers.common.GameTestUtil.setDevices;

public final class CoverAppearanceTest {
    private CoverAppearanceTest() {
    }

    @MinecraftIntegrationTest
    public static void coverShouldLookLikeBlockFromNextToIt(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        for (final Direction side : Direction.values()) {
            for (final Cover cover : List.of(SOLID, HOLLOW)) {
                assertAppearance(helper, CENTER, side, null, cable());
                setCover(helper, CENTER, side, cover);
                assertAppearance(helper, CENTER, side, null, cover.state());
                for (final BlockPos observer : getObservers(side, 0)) {
                    assertAppearance(helper, CENTER, side, observer, cover.state());
                    // There is no cover on the other side
                    assertAppearance(helper, CENTER, side.getOpposite(), observer, cable());
                }
                setCover(helper, CENTER, side, null);
            }
        }
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void onlySolidCoverShouldBeSeenFromInFront(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        for (final Direction side : Direction.values()) {
            for (final Cover cover : List.of(SOLID, HOLLOW)) {
                setCover(helper, CENTER, side, cover);
                // Which of the two sides is used depends on the mod, but the observer can always only see one of them
                for (final Direction querySide : List.of(side, side.getOpposite())) {
                    for (final BlockPos observer : getObservers(side, 1)) {
                        assertAppearance(helper, CENTER, querySide, observer, cover == SOLID ? SOLID.state() : cable());
                    }
                    for (final BlockPos observer : getObservers(side, -1)) {
                        assertAppearance(helper, CENTER, querySide, observer, cable());
                    }
                }
                setCover(helper, CENTER, side, null);
            }
        }
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void blockShouldNotSeeItsOwnCovers(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        for (final Direction side : Direction.values()) {
            setCover(helper, CENTER, side, SOLID);
            assertAppearance(helper, CENTER, side, CENTER, cable());
        }
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void coverOnDeviceShouldLookLikeBlock(final GameTestHelper helper) {
        setDevices(helper).forEach((pos, state) -> {
            final Direction facing = state.getValue(DefaultDirectionType.FACE_CLICKED.getProperty());
            final BlockPos observer = pos.relative(facing.getAxis().isVertical() ? Direction.NORTH : Direction.UP);
            assertAppearance(helper, pos, facing, observer, state);
            setCover(helper, pos, facing, HOLLOW);
            assertAppearance(helper, pos, facing, observer, HOLLOW.state());
        });
        helper.succeed();
    }

    /**
     * @return all positions that are at most one block away and at the given distance in front of the side
     */
    private static List<BlockPos> getObservers(final Direction side, final int distance) {
        final int depth = CENTER.relative(side, distance).get(side.getAxis());
        return BlockPos.betweenClosedStream(CENTER.offset(-1, -1, -1), CENTER.offset(1, 1, 1))
            .filter(pos -> pos.get(side.getAxis()) == depth && !pos.equals(CENTER))
            .map(BlockPos::immutable)
            .toList();
    }

    private static void assertAppearance(final GameTestHelper helper,
                                         final BlockPos pos,
                                         final Direction side,
                                         @Nullable final BlockPos observer,
                                         final BlockState expected) {
        helper.assertValueEqual(
            helper.getBlockState(pos).getAppearance(
                helper.getLevel(),
                helper.absolutePos(pos),
                side,
                observer == null ? null : helper.getBlockState(observer),
                observer == null ? null : helper.absolutePos(observer)
            ),
            expected,
            "Appearance of " + side + " seen from " + observer
        );
    }
}

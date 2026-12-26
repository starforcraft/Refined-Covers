package com.ultramega.refinedcovers.common;

import com.refinedmods.refinedstorage.common.content.Blocks;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;

import static com.ultramega.refinedcovers.common.GameTestUtil.CENTER;
import static com.ultramega.refinedcovers.common.GameTestUtil.HOLLOW;
import static com.ultramega.refinedcovers.common.GameTestUtil.SOLID;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertConnected;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertPlaced;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertSameNetwork;
import static com.ultramega.refinedcovers.common.GameTestUtil.cable;
import static com.ultramega.refinedcovers.common.GameTestUtil.facing;
import static com.ultramega.refinedcovers.common.GameTestUtil.getNetwork;
import static com.ultramega.refinedcovers.common.GameTestUtil.importer;
import static com.ultramega.refinedcovers.common.GameTestUtil.setCover;

public final class CoverNetworkTest {
    private static final BlockPos EAST = CENTER.east();

    private CoverNetworkTest() {
    }

    @MinecraftIntegrationTest
    public static void solidCoverShouldPreventConnectionOnEverySide(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        for (final Direction side : Direction.values()) {
            setCover(helper, CENTER, side, SOLID);
        }
        for (final Direction side : Direction.values()) {
            helper.setBlock(CENTER.relative(side), cable());
        }
        helper.startSequence()
            .thenWaitUntil(() -> getNetwork(helper, CENTER))
            .thenIdle(5)
            .thenExecute(() -> {
                for (final Direction side : Direction.values()) {
                    assertConnected(helper, CENTER, side, false);
                    assertConnected(helper, CENTER.relative(side), side.getOpposite(), false);
                    assertSameNetwork(helper, CENTER, CENTER.relative(side), false);
                }
            })
            .thenSucceed();
    }

    @MinecraftIntegrationTest
    public static void solidCoverShouldPreventConnectionFromBlockPlacedBefore(final GameTestHelper helper) {
        // Same as above, but this time the covered block connects to the existing one
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.EAST, SOLID);
        helper.setBlock(EAST, cable());
        helper.setBlock(EAST.east(), cable());
        helper.startSequence()
            .thenWaitUntil(() -> assertSameNetwork(helper, EAST, EAST.east(), true))
            .thenExecute(() -> {
                assertSameNetwork(helper, CENTER, EAST, false);
                assertConnected(helper, EAST, Direction.WEST, false);
                assertConnected(helper, EAST, Direction.EAST, true);
            })
            .thenSucceed();
    }

    @MinecraftIntegrationTest
    public static void shouldConnectAndDisconnectWhenCoverChanges(final GameTestHelper helper) {
        helper.setBlock(CENTER.west(), cable());
        helper.setBlock(CENTER, cable());
        helper.setBlock(EAST, cable());
        helper.setBlock(EAST.east(), cable());
        helper.startSequence()
            .thenWaitUntil(() -> assertSameNetwork(helper, CENTER.west(), EAST.east(), true))
            .thenExecute(() -> {
                for (int i = 0; i < 3; ++i) {
                    setCover(helper, CENTER, Direction.EAST, SOLID);
                    assertSameNetwork(helper, CENTER.west(), EAST.east(), false);
                    assertSameNetwork(helper, CENTER.west(), CENTER, true);
                    assertSameNetwork(helper, EAST, EAST.east(), true);
                    assertConnected(helper, CENTER, Direction.EAST, false);
                    assertConnected(helper, EAST, Direction.WEST, false);

                    setCover(helper, CENTER, Direction.EAST, null);
                    assertSameNetwork(helper, CENTER.west(), EAST.east(), true);
                    assertConnected(helper, CENTER, Direction.EAST, true);
                    assertConnected(helper, EAST, Direction.WEST, true);
                }
            })
            .thenSucceed();
    }

    @MinecraftIntegrationTest
    public static void shouldStayDisconnectedUntilBothCoversAreGone(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.EAST, SOLID);
        helper.setBlock(EAST, cable());
        setCover(helper, EAST, Direction.WEST, SOLID);
        helper.startSequence()
            .thenWaitUntil(() -> assertSameNetwork(helper, CENTER, EAST, false))
            .thenExecute(() -> {
                setCover(helper, CENTER, Direction.EAST, null);
                assertSameNetwork(helper, CENTER, EAST, false);
                assertConnected(helper, CENTER, Direction.EAST, false);
                setCover(helper, EAST, Direction.WEST, null);
                assertSameNetwork(helper, CENTER, EAST, true);
                assertConnected(helper, CENTER, Direction.EAST, true);
            })
            .thenSucceed();
    }

    @MinecraftIntegrationTest
    public static void hollowCoverShouldKeepNetworkUntouched(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        helper.setBlock(EAST, cable());
        helper.startSequence()
            .thenWaitUntil(() -> assertSameNetwork(helper, CENTER, EAST, true))
            .thenExecute(() -> {
                assertPlaced(helper, CENTER, Direction.EAST, HOLLOW);
                assertPlaced(helper, EAST, Direction.WEST, HOLLOW);
                assertSameNetwork(helper, CENTER, EAST, true);
                assertConnected(helper, CENTER, Direction.EAST, true);
                assertConnected(helper, EAST, Direction.WEST, true);
            })
            .thenSucceed();
    }

    @MinecraftIntegrationTest
    public static void hollowCoverShouldAllowNewConnections(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.EAST, HOLLOW);
        helper.setBlock(EAST, cable());
        helper.startSequence()
            .thenWaitUntil(() -> assertSameNetwork(helper, CENTER, EAST, true))
            .thenExecute(() -> assertConnected(helper, CENTER, Direction.EAST, true))
            .thenSucceed();
    }

    @MinecraftIntegrationTest
    public static void solidCoverShouldPreventConnectionToFullBlock(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.EAST, SOLID);
        helper.setBlock(EAST, Blocks.INSTANCE.getCreativeController().getDefault());
        helper.setBlock(CENTER.west(), Blocks.INSTANCE.getCreativeController().getDefault());
        helper.startSequence()
            .thenWaitUntil(() -> assertSameNetwork(helper, CENTER, CENTER.west(), true))
            .thenExecute(() -> {
                assertSameNetwork(helper, CENTER, EAST, false);
                setCover(helper, CENTER, Direction.EAST, null);
                assertSameNetwork(helper, CENTER, EAST, true);
                assertConnected(helper, CENTER, Direction.EAST, true);
            })
            .thenSucceed();
    }

    @MinecraftIntegrationTest
    public static void devicesShouldNotConnectThroughSolidCover(final GameTestHelper helper) {
        assertNotConnectedThroughSolidCover(helper, GameTestUtil.refinedStorageDevices());
    }

    @MinecraftIntegrationTest
    public static void cableTiersDevicesShouldNotConnectThroughSolidCover(final GameTestHelper helper) {
        assertNotConnectedThroughSolidCover(helper, GameTestUtil.cableTiersDevices());
    }

    private static void assertNotConnectedThroughSolidCover(final GameTestHelper helper, final List<Block> devices) {
        final List<Direction> sides = List.of(Direction.values()).subList(0, devices.size());
        for (int i = 0; i < sides.size(); ++i) {
            final Direction side = sides.get(i);
            final BlockPos pos = CENTER.relative(side);
            helper.setBlock(pos, facing(devices.get(i), side));
            setCover(helper, pos, side.getOpposite(), SOLID);
        }
        helper.setBlock(CENTER, cable());
        helper.startSequence()
            .thenWaitUntil(() -> getNetwork(helper, CENTER))
            .thenIdle(5)
            .thenExecute(() -> {
                for (final Direction side : sides) {
                    assertSameNetwork(helper, CENTER, CENTER.relative(side), false);
                    assertConnected(helper, CENTER, side, false);
                    setCover(helper, CENTER.relative(side), side.getOpposite(), null);
                    assertSameNetwork(helper, CENTER, CENTER.relative(side), true);
                    assertConnected(helper, CENTER, side, true);
                }
            })
            .thenSucceed();
    }

    @MinecraftIntegrationTest
    public static void rotatingShouldKeepBlockedSideDisconnected(final GameTestHelper helper) {
        helper.setBlock(CENTER, importer(Direction.UP));
        setCover(helper, CENTER, Direction.EAST, SOLID);
        helper.setBlock(EAST, cable());
        helper.startSequence()
            .thenWaitUntil(() -> assertSameNetwork(helper, CENTER, EAST, false))
            .thenExecute(() -> helper.setBlock(CENTER, importer(Direction.DOWN)))
            .thenIdle(5)
            .thenExecute(() -> {
                assertSameNetwork(helper, CENTER, EAST, false);
                assertConnected(helper, CENTER, Direction.EAST, false);
                assertConnected(helper, EAST, Direction.WEST, false);
            })
            .thenSucceed();
    }
}

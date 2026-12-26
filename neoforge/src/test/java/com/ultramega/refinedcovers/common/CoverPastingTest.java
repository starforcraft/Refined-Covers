package com.ultramega.refinedcovers.common;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

import static com.ultramega.refinedcovers.common.GameTestUtil.CENTER;
import static com.ultramega.refinedcovers.common.GameTestUtil.SOLID;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertConnected;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertCover;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertSameNetwork;
import static com.ultramega.refinedcovers.common.GameTestUtil.cable;
import static com.ultramega.refinedcovers.common.GameTestUtil.cableTiersDevices;
import static com.ultramega.refinedcovers.common.GameTestUtil.facing;
import static com.ultramega.refinedcovers.common.GameTestUtil.getBlockEntity;
import static com.ultramega.refinedcovers.common.GameTestUtil.getNetwork;
import static com.ultramega.refinedcovers.common.GameTestUtil.setCover;

/**
 * Commands and other mods place a block first, and only load its covers afterward.
 */
public final class CoverPastingTest {
    private static final BlockPos SOURCE = new BlockPos(1, 1, 1);
    private static final BlockPos EAST = CENTER.east();
    private static final BlockPos WEST = CENTER.west();

    private CoverPastingTest() {
    }

    @MinecraftIntegrationTest
    public static void neighborsShouldNotConnectToClonedCover(final GameTestHelper helper) {
        assertPastedCover(helper, cable(), () -> clone(helper));
    }

    @MinecraftIntegrationTest
    public static void neighborsShouldNotConnectToCoverPlacedByCommand(final GameTestHelper helper) {
        assertPastedCover(helper, cable(), () ->
            run(helper, "setblock " + format(helper, CENTER) + " refinedstorage:cable" + save(helper, SOURCE)));
    }

    // The same order as in Building Gadgets
    @MinecraftIntegrationTest
    public static void neighborsShouldNotConnectToCoverLoadedAfterward(final GameTestHelper helper) {
        assertPastedCover(helper, cable(), () -> paste(helper, SOURCE, CENTER));
    }

    @MinecraftIntegrationTest
    public static void neighborsShouldNotConnectToCoverOfPastedDevice(final GameTestHelper helper) {
        final Block importer = cableTiersDevices().getFirst();
        assertPastedCover(helper, facing(importer, Direction.UP), () -> paste(helper, SOURCE, CENTER));
    }

    // Some mods replace the whole block entity, instead of loading the data into the existing one
    @MinecraftIntegrationTest
    public static void neighborsShouldNotConnectToCoverOfReplacedBlockEntity(final GameTestHelper helper) {
        assertPastedCover(helper, cable(), () -> {
            final ServerLevel level = helper.getLevel();
            final BlockPos pos = helper.absolutePos(CENTER);
            final CompoundTag tag = getBlockEntity(helper, SOURCE).saveWithFullMetadata(level.registryAccess());
            level.setBlockAndUpdate(pos, cable());
            final BlockEntity blockEntity = BlockEntity.loadStatic(pos, cable(), tag, level.registryAccess());
            if (blockEntity == null) {
                throw helper.assertionException("Block entity wasn't loaded");
            }
            level.setBlockEntity(blockEntity);
        });
    }

    private static void assertPastedCover(final GameTestHelper helper, final BlockState state, final Runnable paste) {
        helper.setBlock(SOURCE, state);
        // The source has the same connections as the pasted block
        helper.setBlock(SOURCE.west(), cable());
        setCover(helper, SOURCE, Direction.EAST, SOLID);
        helper.setBlock(EAST, cable());
        helper.setBlock(WEST, cable());
        helper.startSequence()
            .thenWaitUntil(() -> {
                getNetwork(helper, SOURCE);
                getNetwork(helper, EAST);
                getNetwork(helper, WEST);
            })
            .thenExecute(paste)
            .thenIdle(5)
            .thenExecute(() -> {
                assertCover(helper, CENTER, Direction.EAST, SOLID);
                assertConnection(helper, CENTER, Direction.EAST, false);
                assertConnection(helper, CENTER, Direction.WEST, true);
            })
            .thenSucceed();
    }

    // The other way around: the data still contains a connection that isn't possible at the new position
    @MinecraftIntegrationTest
    public static void pastedCableShouldNotConnectToCoverOfNeighbor(final GameTestHelper helper) {
        helper.setBlock(SOURCE, cable());
        helper.setBlock(SOURCE.east(), cable());
        helper.setBlock(EAST, cable());
        setCover(helper, EAST, Direction.WEST, SOLID);
        helper.startSequence()
            .thenWaitUntil(() -> {
                getNetwork(helper, SOURCE);
                getNetwork(helper, EAST);
            })
            .thenExecute(() -> {
                assertConnected(helper, SOURCE, Direction.EAST, true);
                clone(helper);
            })
            .thenIdle(5)
            .thenExecute(() -> assertConnection(helper, CENTER, Direction.EAST, false))
            .thenSucceed();
    }

    @MinecraftIntegrationTest
    public static void pastedCablesShouldNotConnectThroughCoverOfEachOther(final GameTestHelper helper) {
        final BlockPos otherSource = SOURCE.east();
        helper.setBlock(SOURCE, cable());
        helper.setBlock(otherSource, cable());
        setCover(helper, otherSource, Direction.WEST, SOLID);
        helper.startSequence()
            .thenWaitUntil(() -> {
                getNetwork(helper, SOURCE);
                getNetwork(helper, otherSource);
            })
            .thenExecute(() -> paste(helper, SOURCE, CENTER))
            .thenIdle(2)
            .thenExecute(() -> paste(helper, otherSource, EAST))
            .thenIdle(5)
            .thenExecute(() -> assertConnection(helper, CENTER, Direction.EAST, false))
            .thenSucceed();
    }

    @MinecraftIntegrationTest
    public static void shouldConnectAndDisconnectWhenDataChanges(final GameTestHelper helper) {
        helper.setBlock(SOURCE, cable());
        setCover(helper, SOURCE, Direction.EAST, SOLID);
        helper.setBlock(CENTER, cable());
        helper.setBlock(EAST, cable());
        helper.startSequence()
            .thenWaitUntil(() -> assertConnection(helper, CENTER, Direction.EAST, true))
            .thenExecute(() -> run(helper, "data merge block " + format(helper, CENTER) + " " + save(helper, SOURCE)))
            .thenIdle(5)
            .thenExecute(() -> {
                assertCover(helper, CENTER, Direction.EAST, SOLID);
                assertConnection(helper, CENTER, Direction.EAST, false);
                run(helper, "data remove block " + format(helper, CENTER) + " refinedcovers:covers");
            })
            .thenIdle(5)
            .thenExecute(() -> {
                assertCover(helper, CENTER, Direction.EAST, null);
                assertConnection(helper, CENTER, Direction.EAST, true);
            })
            .thenSucceed();
    }

    private static void assertConnection(final GameTestHelper helper,
                                         final BlockPos pos,
                                         final Direction side,
                                         final boolean expected) {
        assertSameNetwork(helper, pos, pos.relative(side), expected);
        assertConnected(helper, pos, side, expected);
        assertConnected(helper, pos.relative(side), side.getOpposite(), expected);
    }

    private static void clone(final GameTestHelper helper) {
        final String source = format(helper, SOURCE);
        run(helper, "clone " + source + " " + source + " " + format(helper, CENTER));
    }

    private static void paste(final GameTestHelper helper, final BlockPos from, final BlockPos to) {
        final ServerLevel level = helper.getLevel();
        final CompoundTag tag = save(helper, from);
        level.setBlockAndUpdate(helper.absolutePos(to), helper.getBlockState(from));
        getBlockEntity(helper, to).loadCustomOnly(
            TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag)
        );
    }

    private static CompoundTag save(final GameTestHelper helper, final BlockPos pos) {
        final HolderLookup.Provider registries = helper.getLevel().registryAccess();
        return getBlockEntity(helper, pos).saveCustomOnly(registries);
    }

    private static String format(final GameTestHelper helper, final BlockPos pos) {
        final BlockPos absolutePos = helper.absolutePos(pos);
        return absolutePos.getX() + " " + absolutePos.getY() + " " + absolutePos.getZ();
    }

    private static void run(final GameTestHelper helper, final String command) {
        final ServerLevel level = helper.getLevel();
        final CommandSourceStack source = level.getServer().createCommandSourceStack().withLevel(level);
        level.getServer().getCommands().performPrefixedCommand(source, command);
    }
}

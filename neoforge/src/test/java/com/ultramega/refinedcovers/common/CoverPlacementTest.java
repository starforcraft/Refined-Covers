package com.ultramega.refinedcovers.common;

import com.ultramega.refinedcovers.common.cover.Cover;
import com.ultramega.refinedcovers.common.cover.CoverType;
import com.ultramega.refinedcovers.common.registry.Tags;

import com.refinedmods.refinedstorage.common.networking.CableBlock;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalCableBlock;
import com.refinedmods.refinedstorage.common.support.direction.DefaultDirectionType;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static com.ultramega.refinedcovers.common.GameTestUtil.CENTER;
import static com.ultramega.refinedcovers.common.GameTestUtil.HOLLOW;
import static com.ultramega.refinedcovers.common.GameTestUtil.SOLID;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertCover;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertNotPlaced;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertPlaced;
import static com.ultramega.refinedcovers.common.GameTestUtil.cable;
import static com.ultramega.refinedcovers.common.GameTestUtil.createPlayer;
import static com.ultramega.refinedcovers.common.GameTestUtil.createStack;
import static com.ultramega.refinedcovers.common.GameTestUtil.importer;
import static com.ultramega.refinedcovers.common.GameTestUtil.middle;
import static com.ultramega.refinedcovers.common.GameTestUtil.setDevices;
import static com.ultramega.refinedcovers.common.GameTestUtil.use;
import static com.ultramega.refinedcovers.common.GameTestUtil.whenForbidden;
import static com.ultramega.refinedcovers.common.GameTestUtil.whenReady;

public final class CoverPlacementTest {
    private CoverPlacementTest() {
    }

    @MinecraftIntegrationTest
    public static void shouldOnlySupportCablesAndDevicesOnCables(final GameTestHelper helper) {
        int supported = 0;
        for (final Block block : BuiltInRegistries.BLOCK) {
            final boolean expected = block instanceof CableBlock || block instanceof AbstractDirectionalCableBlock;
            helper.assertValueEqual(block.defaultBlockState().is(Tags.COVERABLE), expected, block + " is coverable");
            supported += expected ? 1 : 0;
        }
        // 6 types of blocks of Refined Storage, and 4 types in 4 tiers of Cable Tiers, all of them in 16 colors
        helper.assertValueEqual(supported, (6 + 4 * 4) * 16, "Amount of coverable blocks");
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void shouldPlaceOnEverySide(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        whenReady(helper, () -> {
            for (final Direction side : Direction.values()) {
                final Cover cover = side.getAxis() == Direction.Axis.Y ? HOLLOW : SOLID;
                assertPlaced(helper, CENTER, side, cover);
                // There is only space for one
                assertNotPlaced(helper, CENTER, side, SOLID);
                assertNotPlaced(helper, CENTER, side, HOLLOW);
            }
        });
    }

    @MinecraftIntegrationTest
    public static void shouldPlaceOnEveryDevice(final GameTestHelper helper) {
        final Map<BlockPos, BlockState> devices = setDevices(helper);
        whenReady(helper, devices.keySet(), () -> devices.forEach((pos, state) -> {
            final Direction facing = state.getValue(DefaultDirectionType.FACE_CLICKED.getProperty());
            // The front has to stay open
            assertNotPlaced(helper, pos, facing, SOLID);
            assertPlaced(helper, pos, facing, HOLLOW);
            assertPlaced(helper, pos, facing.getOpposite(), SOLID);
        }));
    }

    @MinecraftIntegrationTest
    public static void shouldNotPlaceSolidCoverOnConnectedSide(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        helper.setBlock(CENTER.east(), cable());
        whenReady(helper, () -> {
            assertNotPlaced(helper, CENTER, Direction.EAST, SOLID);
            assertPlaced(helper, CENTER, Direction.EAST, HOLLOW);
            assertPlaced(helper, CENTER, Direction.WEST, SOLID);
        });
    }

    @MinecraftIntegrationTest
    public static void shouldPlaceByClickingOnNeighbor(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        helper.setBlock(CENTER.below(), Blocks.STONE);
        whenReady(helper, () -> {
            final ItemStack stack = createStack(SOLID, 2);
            final InteractionResult result = use(
                helper, createPlayer(helper), stack, CENTER.below(), Direction.UP, middle(Direction.UP, 0));
            helper.assertTrue(result.consumesAction(), "Should be placed");
            helper.assertValueEqual(stack.getCount(), 1, "Count");
            assertCover(helper, CENTER, Direction.DOWN, SOLID);
        });
    }

    @MinecraftIntegrationTest
    public static void shouldOpenScreenWhenClickingOnFrontOfDevice(final GameTestHelper helper) {
        helper.setBlock(CENTER, importer(Direction.NORTH));
        whenReady(helper, () -> {
            final ItemStack stack = createStack(HOLLOW, 2);
            final InteractionResult result = use(
                helper, createPlayer(helper), stack, CENTER, Direction.NORTH, middle(Direction.NORTH, 0));
            helper.assertTrue(result.consumesAction(), "Should open the screen");
            helper.assertValueEqual(stack.getCount(), 2, "Count");
            assertCover(helper, CENTER, Direction.NORTH, null);
        });
    }

    @MinecraftIntegrationTest
    public static void shouldNotHaveToSneakWhenClickingOnCablePartOfDevice(final GameTestHelper helper) {
        helper.setBlock(CENTER, importer(Direction.NORTH));
        whenReady(helper, () -> {
            final ItemStack stack = createStack(SOLID, 2);
            use(helper, createPlayer(helper), stack, CENTER, Direction.UP, middle(Direction.UP, 6 / 16D));
            helper.assertValueEqual(stack.getCount(), 1, "Count");
            assertCover(helper, CENTER, Direction.UP, SOLID);
        });
    }

    @MinecraftIntegrationTest
    public static void shouldNotPlaceOnOtherBlocks(final GameTestHelper helper) {
        final Block[] blocks = {
            Blocks.STONE,
            com.refinedmods.refinedstorage.common.content.Blocks.INSTANCE.getCreativeController().getDefault(),
            com.refinedmods.refinedstorage.common.content.Blocks.INSTANCE.getInterface()
        };
        for (final Block block : blocks) {
            helper.setBlock(CENTER, block);
            final ItemStack stack = createStack(SOLID, 2);
            final ServerPlayer player = createPlayer(helper);
            GameTestUtil.sneak(player);
            use(helper, player, stack, CENTER, Direction.UP, middle(Direction.UP, 0));
            helper.assertValueEqual(stack.getCount(), 2, "Count after using it on " + block);
        }
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void shouldNotPlaceUnsupportedBlock(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        whenReady(helper, () -> {
            final Block[] blocks = {Blocks.CHEST, Blocks.STONE_SLAB, Blocks.TORCH, Blocks.AIR, Blocks.WATER, Blocks.FURNACE};
            for (final Block block : blocks) {
                assertNotPlaced(helper, CENTER, Direction.UP, new Cover(block, CoverType.SOLID));
                assertNotPlaced(helper, CENTER, Direction.UP, new Cover(block, CoverType.HOLLOW));
            }
        });
    }

    @MinecraftIntegrationTest
    public static void shouldNotUseUpItemInCreativeMode(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        whenReady(helper, () -> {
            final ServerPlayer player = createPlayer(helper);
            player.setGameMode(GameType.CREATIVE);
            final ItemStack stack = createStack(SOLID, 1);
            use(helper, player, stack, CENTER, Direction.UP, middle(Direction.UP, 6 / 16D));
            helper.assertValueEqual(stack.getCount(), 1, "Count");
            assertCover(helper, CENTER, Direction.UP, SOLID);
        });
    }

    @MinecraftIntegrationTest
    public static void shouldNotPlaceInAdventureMode(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        whenReady(helper, () -> {
            final ServerPlayer player = createPlayer(helper);
            player.setGameMode(GameType.ADVENTURE);
            final ItemStack stack = createStack(SOLID, 2);
            use(helper, player, stack, CENTER, Direction.UP, middle(Direction.UP, 6 / 16D));
            helper.assertValueEqual(stack.getCount(), 2, "Count");
            assertCover(helper, CENTER, Direction.UP, null);
        });
    }

    @MinecraftIntegrationTest
    public static void shouldNotPlaceWithoutPermission(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        whenForbidden(helper, () -> {
            assertNotPlaced(helper, CENTER, Direction.UP, SOLID);
            assertNotPlaced(helper, CENTER, Direction.DOWN, HOLLOW);
        });
    }

    @MinecraftIntegrationTest
    public static void shouldPlaceAgainstConnectedDevice(final GameTestHelper helper) {
        final BlockPos importerPos = CENTER.west();
        helper.setBlock(CENTER, cable());
        helper.setBlock(importerPos, importer(Direction.WEST));
        whenReady(helper, () -> {
            assertNotPlaced(helper, importerPos, Direction.EAST, SOLID);
            assertPlaced(helper, importerPos, Direction.EAST, HOLLOW);
            assertPlaced(helper, CENTER, Direction.WEST, HOLLOW);
        });
    }
}

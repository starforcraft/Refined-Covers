package com.ultramega.refinedcovers.common;

import com.ultramega.refinedcovers.common.cover.CoverShapes;

import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.support.direction.DefaultDirectionType;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import static com.ultramega.refinedcovers.common.GameTestUtil.CENTER;
import static com.ultramega.refinedcovers.common.GameTestUtil.HOLLOW;
import static com.ultramega.refinedcovers.common.GameTestUtil.SOLID;
import static com.ultramega.refinedcovers.common.GameTestUtil.TAG_ATTACHMENTS;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertCover;
import static com.ultramega.refinedcovers.common.GameTestUtil.assertPlaced;
import static com.ultramega.refinedcovers.common.GameTestUtil.cable;
import static com.ultramega.refinedcovers.common.GameTestUtil.count;
import static com.ultramega.refinedcovers.common.GameTestUtil.countDropped;
import static com.ultramega.refinedcovers.common.GameTestUtil.createPlayer;
import static com.ultramega.refinedcovers.common.GameTestUtil.createStack;
import static com.ultramega.refinedcovers.common.GameTestUtil.devices;
import static com.ultramega.refinedcovers.common.GameTestUtil.getNetwork;
import static com.ultramega.refinedcovers.common.GameTestUtil.importer;
import static com.ultramega.refinedcovers.common.GameTestUtil.middle;
import static com.ultramega.refinedcovers.common.GameTestUtil.setCover;
import static com.ultramega.refinedcovers.common.GameTestUtil.setDevices;
import static com.ultramega.refinedcovers.common.GameTestUtil.sneak;
import static com.ultramega.refinedcovers.common.GameTestUtil.use;
import static com.ultramega.refinedcovers.common.GameTestUtil.whenForbidden;
import static com.ultramega.refinedcovers.common.GameTestUtil.whenReady;
import static com.ultramega.refinedcovers.common.GameTestUtil.wrench;

public final class CoverRemovalTest {
    private CoverRemovalTest() {
    }

    @MinecraftIntegrationTest
    public static void shouldDropCoversWhenBroken(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        whenReady(helper, () -> {
            assertPlaced(helper, CENTER, Direction.UP, SOLID);
            assertPlaced(helper, CENTER, Direction.WEST, SOLID);
            assertPlaced(helper, CENTER, Direction.EAST, HOLLOW);
            helper.getLevel().destroyBlock(helper.absolutePos(CENTER), true);
            assertDropped(helper);
        });
    }

    @MinecraftIntegrationTest
    public static void shouldDropCoversWhenBrokenByPlayer(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        whenReady(helper, () -> {
            assertPlaced(helper, CENTER, Direction.UP, SOLID);
            assertPlaced(helper, CENTER, Direction.WEST, SOLID);
            assertPlaced(helper, CENTER, Direction.EAST, HOLLOW);
            createPlayer(helper).gameMode.destroyBlock(helper.absolutePos(CENTER));
            assertDropped(helper);
        });
    }

    @MinecraftIntegrationTest
    public static void shouldNotDropCoversWhenBrokenInCreative(final GameTestHelper helper) {
        final Map<BlockPos, BlockState> blocks = setDevices(helper);
        helper.setBlock(CENTER, cable());
        blocks.put(CENTER, cable());
        whenReady(helper, blocks.keySet(), () -> {
            final ServerPlayer player = createPlayer(helper);
            player.setGameMode(GameType.CREATIVE);
            for (final BlockPos pos : blocks.keySet()) {
                for (final Direction side : Direction.values()) {
                    setCover(helper, pos, side, HOLLOW);
                }
                player.gameMode.destroyBlock(helper.absolutePos(pos));
                helper.assertBlockPresent(Blocks.AIR, pos);
            }
            helper.assertEntityNotPresent(EntityType.ITEM);
        });
    }

    /**
     * Other mods also ask whether a block may be broken without breaking it afterward.
     */
    @MinecraftIntegrationTest
    public static void shouldKeepCoversWhenNotBrokenInCreative(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.UP, SOLID);
        helper.startSequence()
            .thenWaitUntil(() -> getNetwork(helper, CENTER))
            .thenExecute(() -> {
                assertCanBreakInCreative(helper);
                assertCover(helper, CENTER, Direction.UP, SOLID);
            })
            .thenIdle(1)
            .thenExecute(() -> {
                assertCover(helper, CENTER, Direction.UP, SOLID);
                helper.getLevel().destroyBlock(helper.absolutePos(CENTER), true);
                helper.assertValueEqual(countDropped(helper, createStack(SOLID, 1)), 1, "Dropped covers");
            })
            .thenSucceed();
    }

    /**
     * A destructor inserts the loot into its network. In a creative world, its fake player is in creative mode as well.
     */
    @MinecraftIntegrationTest
    public static void shouldAddCoversToLootOfDestructorInCreative(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.UP, SOLID);
        whenReady(helper, () -> {
            assertCanBreakInCreative(helper);
            final ServerLevel level = helper.getLevel();
            final BlockPos pos = helper.absolutePos(CENTER);
            final ServerPlayer player = createPlayer(helper);
            player.setGameMode(GameType.CREATIVE);
            final List<ItemStack> loot = Block.getDrops(
                level.getBlockState(pos),
                level,
                pos,
                level.getBlockEntity(pos),
                player,
                ItemStack.EMPTY
            );
            level.removeBlock(pos, false);
            helper.assertValueEqual(loot.size(), 2, "Loot");
            helper.assertTrue(ItemStack.matches(loot.getLast(), createStack(SOLID, 1)), "Loot should contain the cover");
            helper.assertEntityNotPresent(EntityType.ITEM);
        });
    }

    // Nothing survives an explosion of this size
    @MinecraftIntegrationTest
    public static void shouldNotDropCoversDestroyedByExplosion(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.UP, SOLID);
        final LootParams.Builder params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
            .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
            .withParameter(LootContextParams.BLOCK_ENTITY, helper.getBlockEntity(CENTER, BlockEntity.class));
        helper.assertValueEqual(cable().getDrops(params).size(), 2, "Drops without an explosion");
        params.withParameter(LootContextParams.EXPLOSION_RADIUS, Float.MAX_VALUE);
        helper.assertValueEqual(cable().getDrops(params).size(), 0, "Drops of an explosion");
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void shouldNotNameCoversLikeTheirDevice(final GameTestHelper helper) {
        helper.setBlock(CENTER, importer(Direction.NORTH));
        setCover(helper, CENTER, Direction.UP, SOLID);
        whenReady(helper, () -> {
            final BlockPos pos = helper.absolutePos(CENTER);
            helper.getLevel().getServer().getCommands().performPrefixedCommand(
                helper.getLevel().getServer().createCommandSourceStack().withLevel(helper.getLevel()),
                "data merge block " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " {CustomName:\"Named\"}"
            );
            helper.getLevel().destroyBlock(pos, true);
            helper.assertTrue(
                getDroppedDevices(helper, 1).getFirst().has(DataComponents.CUSTOM_NAME),
                "The device should keep its name"
            );
            helper.assertValueEqual(countDropped(helper, createStack(SOLID, 1)), 1, "Dropped covers");
        });
    }

    // By default, TNT doesn't destroy any drops
    @MinecraftIntegrationTest
    public static void shouldDropCoversWhenBlownUpByTnt(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.UP, SOLID);
        whenReady(helper, () -> {
            final Vec3 pos = Vec3.atCenterOf(helper.absolutePos(CENTER.above()));
            helper.getLevel().explode(null, pos.x, pos.y, pos.z, 2, Level.ExplosionInteraction.TNT);
            helper.assertBlockPresent(Blocks.AIR, CENTER);
            helper.assertValueEqual(countDropped(helper, createStack(SOLID, 1)), 1, "Dropped covers");
        });
    }

    /**
     * For example with /setblock, which doesn't drop the cable either.
     */
    @MinecraftIntegrationTest
    public static void shouldNotDropCoversWhenReplaced(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.UP, SOLID);
        whenReady(helper, () -> {
            helper.setBlock(CENTER, Blocks.STONE);
            helper.assertEntityNotPresent(EntityType.ITEM);
        });
    }

    @MinecraftIntegrationTest
    public static void shouldDropCoversWhenDismantled(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        whenReady(helper, () -> {
            assertPlaced(helper, CENTER, Direction.UP, SOLID);
            assertPlaced(helper, CENTER, Direction.WEST, SOLID);
            assertPlaced(helper, CENTER, Direction.EAST, HOLLOW);
            final ServerPlayer player = createPlayer(helper);
            sneak(player);
            use(helper, player, wrench(), CENTER, Direction.NORTH, middle(Direction.NORTH, 6 / 16D));
            assertDropped(helper);
        });
    }

    /**
     * Unlike cables, devices keep their data when they are dismantled. The covers can't be part of it: they are dropped.
     */
    @MinecraftIntegrationTest
    public static void shouldNotDuplicateCoversOfDismantledDevices(final GameTestHelper helper) {
        final Map<BlockPos, BlockState> devices = setDevices(helper);
        whenReady(helper, devices.keySet(), () -> {
            final ServerPlayer player = createPlayer(helper);
            sneak(player);
            devices.forEach((pos, state) -> {
                setCover(helper, pos, state.getValue(DefaultDirectionType.FACE_CLICKED.getProperty()), HOLLOW);
                use(helper, player, wrench(), pos, Direction.UP, new Vec3(0.5, 0.5, 0.5));
                helper.assertBlockPresent(Blocks.AIR, pos);
            });
            for (final ItemStack stack : getDroppedDevices(helper, devices.size())) {
                final TypedEntityData<?> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
                helper.assertTrue(data != null, stack + " should have kept its data");
                helper.assertFalse(data.contains(TAG_ATTACHMENTS), stack + " should not have kept its covers");
            }
            helper.assertValueEqual(countDropped(helper, createStack(HOLLOW, 1)), devices.size(), "Dropped covers");
        });
    }

    @MinecraftIntegrationTest
    public static void shouldNotDuplicateCoversOfBrokenDevices(final GameTestHelper helper) {
        final Map<BlockPos, BlockState> devices = setDevices(helper);
        whenReady(helper, devices.keySet(), () -> {
            final ServerPlayer player = createPlayer(helper);
            devices.forEach((pos, state) -> {
                setCover(helper, pos, state.getValue(DefaultDirectionType.FACE_CLICKED.getProperty()), HOLLOW);
                player.gameMode.destroyBlock(helper.absolutePos(pos));
                helper.assertBlockPresent(Blocks.AIR, pos);
            });
            for (final ItemStack stack : getDroppedDevices(helper, devices.size())) {
                final TypedEntityData<?> data = stack.get(DataComponents.BLOCK_ENTITY_DATA);
                helper.assertFalse(
                    data != null && data.contains(TAG_ATTACHMENTS),
                    stack + " should not have kept its covers"
                );
            }
            helper.assertValueEqual(countDropped(helper, createStack(HOLLOW, 1)), devices.size(), "Dropped covers");
        });
    }

    @MinecraftIntegrationTest
    public static void shouldTakeCoverWithWrench(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        whenReady(helper, () -> {
            assertPlaced(helper, CENTER, Direction.UP, SOLID);
            assertPlaced(helper, CENTER, Direction.WEST, HOLLOW);
            final ServerPlayer player = createPlayer(helper);
            use(helper, player, wrench(), CENTER, Direction.UP, middle(Direction.UP, 0));
            assertCover(helper, CENTER, Direction.UP, null);
            assertCover(helper, CENTER, Direction.WEST, HOLLOW);
            helper.assertValueEqual(count(player, createStack(SOLID, 1)), 1, "Covers in the inventory");

            // Hit the inside of the cover while sneaking
            sneak(player);
            use(helper, player, wrench(), CENTER, Direction.EAST,
                new Vec3((double) CoverShapes.THICKNESS / CoverShapes.SIZE, 0.1, 0.1));
            assertCover(helper, CENTER, Direction.WEST, null);
            helper.assertValueEqual(count(player, createStack(HOLLOW, 1)), 1, "Hollow covers in the inventory");
            helper.assertBlockPresent(cable().getBlock(), CENTER);
        });
    }

    @MinecraftIntegrationTest
    public static void shouldNotTakeCoverWithoutPermission(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.UP, SOLID);
        whenForbidden(helper, () -> {
            final ServerPlayer player = createPlayer(helper);
            use(helper, player, wrench(), CENTER, Direction.UP, middle(Direction.UP, 0));
            assertCover(helper, CENTER, Direction.UP, SOLID);
            helper.assertValueEqual(count(player, createStack(SOLID, 1)), 0, "Covers in the inventory");
        });
    }

    @MinecraftIntegrationTest
    public static void shouldKeepCoversWhenDismantledWithoutPermission(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.UP, SOLID);
        whenForbidden(helper, () -> {
            final ServerPlayer player = createPlayer(helper);
            sneak(player);
            use(helper, player, wrench(), CENTER, Direction.NORTH, middle(Direction.NORTH, 6 / 16D));
            helper.assertBlockPresent(cable().getBlock(), CENTER);
            assertCover(helper, CENTER, Direction.UP, SOLID);
            helper.assertValueEqual(countDropped(helper, createStack(SOLID, 1)), 0, "Dropped covers");
        });
    }

    @MinecraftIntegrationTest
    public static void shouldRotateDeviceThroughHoleOfHollowCover(final GameTestHelper helper) {
        helper.setBlock(CENTER, importer(Direction.NORTH));
        whenReady(helper, () -> {
            assertPlaced(helper, CENTER, Direction.NORTH, HOLLOW);
            use(helper, createPlayer(helper), wrench(), CENTER, Direction.NORTH, middle(Direction.NORTH, 0));
            assertCover(helper, CENTER, Direction.NORTH, HOLLOW);
            helper.assertBlockProperty(
                CENTER,
                DefaultDirectionType.FACE_CLICKED.getProperty(),
                facing -> facing != Direction.NORTH,
                net.minecraft.network.chat.Component.literal("Should be rotated")
            );
        });
    }

    @MinecraftIntegrationTest
    public static void shouldNotRotateTowardsSolidCover(final GameTestHelper helper) {
        helper.setBlock(CENTER, importer(Direction.NORTH));
        whenReady(helper, () -> {
            for (final Direction side : Direction.values()) {
                if (side != Direction.NORTH && side != Direction.WEST) {
                    assertPlaced(helper, CENTER, side, SOLID);
                }
            }
            final ServerPlayer player = createPlayer(helper);
            final Direction[] expectedDirections = {Direction.WEST, Direction.NORTH, Direction.WEST};
            for (final Direction expected : expectedDirections) {
                use(helper, player, wrench(), CENTER, Direction.NORTH, new Vec3(0.5, 0.5, 6 / 16D));
                helper.assertBlockProperty(CENTER, DefaultDirectionType.FACE_CLICKED.getProperty(), expected);
            }
            assertPlaced(helper, CENTER, Direction.NORTH, SOLID);
            // There is no other side left
            use(helper, player, wrench(), CENTER, Direction.NORTH, new Vec3(0.5, 0.5, 6 / 16D));
            helper.assertBlockProperty(CENTER, DefaultDirectionType.FACE_CLICKED.getProperty(), Direction.WEST);
        });
    }

    @MinecraftIntegrationTest
    public static void attachedBlockShouldPopOffTogetherWithCover(final GameTestHelper helper) {
        helper.setBlock(CENTER, cable());
        setCover(helper, CENTER, Direction.EAST, SOLID);
        helper.setBlock(
            CENTER.east(),
            Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING, Direction.EAST)
        );
        helper.startSequence()
            .thenIdle(5)
            .thenExecute(() -> {
                helper.assertBlockPresent(Blocks.WALL_TORCH, CENTER.east());
                setCover(helper, CENTER, Direction.EAST, null);
            })
            .thenIdle(5)
            .thenExecute(() -> helper.assertBlockPresent(Blocks.AIR, CENTER.east()))
            .thenSucceed();
    }

    private static void assertDropped(final GameTestHelper helper) {
        helper.assertBlockPresent(Blocks.AIR, CENTER);
        helper.assertValueEqual(countDropped(helper, new ItemStack(cable().getBlock())), 1, "Dropped cables");
        helper.assertValueEqual(countDropped(helper, createStack(SOLID, 1)), 2, "Dropped covers");
        helper.assertValueEqual(countDropped(helper, createStack(HOLLOW, 1)), 1, "Dropped hollow covers");
    }

    private static List<ItemStack> getDroppedDevices(final GameTestHelper helper, final int expectedCount) {
        final List<ItemStack> stacks = helper.getEntities(EntityType.ITEM)
            .stream()
            .map(ItemEntity::getItem)
            .filter(stack -> devices().contains(Block.byItem(stack.getItem())))
            .toList();
        helper.assertValueEqual(stacks.stream().mapToInt(ItemStack::getCount).sum(), expectedCount, "Dropped devices");
        return stacks;
    }

    private static void assertCanBreakInCreative(final GameTestHelper helper) {
        final ServerPlayer player = createPlayer(helper);
        player.setGameMode(GameType.CREATIVE);
        helper.assertTrue(
            Platform.INSTANCE.canBreakBlock(
                helper.getLevel(),
                helper.absolutePos(CENTER),
                helper.getBlockState(CENTER),
                player
            ),
            "Should be allowed to break"
        );
    }
}

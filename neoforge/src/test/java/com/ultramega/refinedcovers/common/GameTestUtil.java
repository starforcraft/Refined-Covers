package com.ultramega.refinedcovers.common;

import com.ultramega.refinedcovers.common.cover.Cover;
import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.CoverType;
import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.common.registry.Items;

import com.refinedmods.refinedstorage.api.network.Network;
import com.refinedmods.refinedstorage.common.api.support.network.AbstractNetworkNodeContainerBlockEntity;
import com.refinedmods.refinedstorage.common.content.Blocks;
import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;
import com.refinedmods.refinedstorage.common.support.direction.DefaultDirectionType;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import com.mojang.authlib.GameProfile;
import com.ultramega.cabletiers.common.CableTiers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jspecify.annotations.Nullable;

final class GameTestUtil {
    static final BlockPos CENTER = new BlockPos(4, 4, 4);
    static final String TAG_ATTACHMENTS = "attachments";
    static final Cover SOLID = new Cover(net.minecraft.world.level.block.Blocks.STONE, CoverType.SOLID);
    static final Cover HOLLOW = new Cover(net.minecraft.world.level.block.Blocks.OAK_PLANKS, CoverType.HOLLOW);

    private GameTestUtil() {
    }

    static BlockState cable() {
        return Blocks.INSTANCE.getCable().getDefault().defaultBlockState();
    }

    static BlockState importer(final Direction facing) {
        return facing(Blocks.INSTANCE.getImporter().getDefault(), facing);
    }

    static BlockState facing(final Block block, final Direction facing) {
        return block.defaultBlockState().setValue(
            DefaultDirectionType.FACE_CLICKED.getProperty(),
            facing
        );
    }

    static List<Block> devices() {
        return Stream.concat(refinedStorageDevices().stream(), cableTiersDevices().stream()).toList();
    }

    static List<Block> refinedStorageDevices() {
        return List.of(
            Blocks.INSTANCE.getImporter().getDefault(),
            Blocks.INSTANCE.getExporter().getDefault(),
            Blocks.INSTANCE.getExternalStorage().getDefault(),
            Blocks.INSTANCE.getConstructor().getDefault(),
            Blocks.INSTANCE.getDestructor().getDefault()
        );
    }

    static List<Block> cableTiersDevices() {
        final var blocks = com.ultramega.cabletiers.common.registry.Blocks.INSTANCE;
        return List.of(
            blocks.getTieredImporters(CableTiers.ELITE).getDefault(),
            blocks.getTieredExporters(CableTiers.ULTRA).getDefault(),
            blocks.getTieredConstructors(CableTiers.MEGA).getDefault(),
            blocks.getTieredDestructors(CableTiers.CREATIVE).getDefault()
        );
    }

    /**
     * Refined Storage creates the network one tick after placing a block. Until then, nobody is allowed to build.
     */
    static void whenReady(final GameTestHelper helper, final Runnable test) {
        whenReady(helper, List.of(CENTER), test);
    }

    static void whenReady(final GameTestHelper helper, final Collection<BlockPos> positions, final Runnable test) {
        helper.startSequence()
            .thenWaitUntil(() -> positions.forEach(pos -> getNetwork(helper, pos)))
            .thenExecute(test)
            .thenSucceed();
    }

    /**
     * Connects the center to a security manager without any cards: this way, nobody has any permissions.
     */
    static void whenForbidden(final GameTestHelper helper, final Runnable test) {
        helper.setBlock(CENTER.east(), Blocks.INSTANCE.getSecurityManager().getDefault());
        helper.setBlock(CENTER.west(), Blocks.INSTANCE.getCreativeController().getDefault());
        final ServerPlayer player = createPlayer(helper);
        helper.startSequence()
            .thenWaitUntil(() -> {
                getNetwork(helper, CENTER);
                helper.assertFalse(
                    getBlockEntity(helper, CENTER).getContainerProvider().canBuild(player),
                    "The security manager is not active yet"
                );
            })
            .thenExecute(test)
            .thenSucceed();
    }

    /**
     * Places all devices in all directions, without any of them touching each other.
     */
    static Map<BlockPos, BlockState> setDevices(final GameTestHelper helper) {
        final Map<BlockPos, BlockState> devices = new HashMap<>();
        for (final Block device : devices()) {
            for (final Direction facing : Direction.values()) {
                final int i = devices.size();
                final BlockPos pos = new BlockPos(i % 5 * 2, 1 + i / 25 * 2, i / 5 % 5 * 2);
                final BlockState state = facing(device, facing);
                helper.setBlock(pos, state);
                devices.put(pos, state);
            }
        }
        return devices;
    }

    static ServerPlayer createPlayer(final GameTestHelper helper) {
        final ServerPlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "Tester"));
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    static void sneak(final ServerPlayer player) {
        player.setShiftKeyDown(true);
        player.setPose(Pose.CROUCHING);
    }

    static ItemStack createStack(final Cover cover, final int count) {
        return Items.INSTANCE.getCover(cover.type()).createStack(cover.block(), count);
    }

    /**
     * Uses an item on a block, in the same way as when a player clicks on it.
     */
    static InteractionResult use(final GameTestHelper helper,
                                 final ServerPlayer player,
                                 final ItemStack stack,
                                 final BlockPos pos,
                                 final Direction side,
                                 final Vec3 location) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        final BlockPos absolutePos = helper.absolutePos(pos);
        return player.gameMode.useItemOn(
            player,
            helper.getLevel(),
            stack,
            InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atLowerCornerOf(absolutePos).add(location), side, absolutePos, false)
        );
    }

    /**
     * @return the middle of a side, at the given distance from the outside of the block
     */
    static Vec3 middle(final Direction side, final double depth) {
        return new Vec3(0.5, 0.5, 0.5).add(side.getUnitVec3().scale(0.5 - depth));
    }

    private static ItemStack place(final GameTestHelper helper,
                                   final BlockPos pos,
                                   final Direction side,
                                   final Cover cover) {
        final ItemStack stack = createStack(cover, 2);
        final ServerPlayer player = createPlayer(helper);
        // Otherwise, the screen is opened when clicking on the front of a device
        sneak(player);
        use(helper, player, stack, pos, side, middle(side, 6 / 16D));
        return stack;
    }

    static void assertPlaced(final GameTestHelper helper,
                             final BlockPos pos,
                             final Direction side,
                             final Cover cover) {
        final ItemStack stack = place(helper, pos, side, cover);
        helper.assertValueEqual(stack.getCount(), 1, cover + " on " + side + ": count after placing");
        assertCover(helper, pos, side, cover);
    }

    static void assertNotPlaced(final GameTestHelper helper,
                                final BlockPos pos,
                                final Direction side,
                                final Cover cover) {
        final Cover before = getCovers(helper, pos).get(side);
        final ItemStack stack = place(helper, pos, side, cover);
        helper.assertValueEqual(stack.getCount(), 2, cover + " on " + side + ": count after not placing");
        assertCover(helper, pos, side, before);
    }

    static AbstractCableLikeBlockEntity<?> getBlockEntity(final GameTestHelper helper, final BlockPos pos) {
        return helper.getBlockEntity(pos, AbstractCableLikeBlockEntity.class);
    }

    static Covers getCovers(final GameTestHelper helper, final BlockPos pos) {
        return CoverManager.getCovers(getBlockEntity(helper, pos));
    }

    static void setCover(final GameTestHelper helper,
                         final BlockPos pos,
                         final Direction side,
                         @Nullable final Cover cover) {
        CoverManager.setCover(getBlockEntity(helper, pos), side, cover);
    }

    static void assertCover(final GameTestHelper helper,
                            final BlockPos pos,
                            final Direction side,
                            @Nullable final Cover cover) {
        final Cover actual = getCovers(helper, pos).get(side);
        helper.assertTrue(
            cover == null ? actual == null : cover.equals(actual),
            "Cover on " + side + " should be " + cover + ", but is " + actual
        );
    }

    static void assertConnected(final GameTestHelper helper,
                                final BlockPos pos,
                                final Direction side,
                                final boolean expected) {
        helper.assertValueEqual(
            getBlockEntity(helper, pos).getConnections().isConnected(side),
            expected,
            pos + " is connected to " + side
        );
    }

    static Network getNetwork(final GameTestHelper helper, final BlockPos pos) {
        final Network network = helper.getBlockEntity(pos, AbstractNetworkNodeContainerBlockEntity.class)
            .getContainerProvider()
            .getContainers()
            .iterator()
            .next()
            .getNode()
            .getNetwork();
        if (network == null) {
            throw helper.assertionException("No network at " + pos);
        }
        return network;
    }

    static void assertSameNetwork(final GameTestHelper helper,
                                  final BlockPos pos,
                                  final BlockPos otherPos,
                                  final boolean expected) {
        helper.assertValueEqual(
            getNetwork(helper, pos) == getNetwork(helper, otherPos),
            expected,
            pos + " and " + otherPos + " are in the same network"
        );
    }

    static int countDropped(final GameTestHelper helper, final ItemStack stack) {
        return helper.getEntities(EntityType.ITEM)
            .stream()
            .filter(entity -> ItemStack.isSameItemSameComponents(entity.getItem(), stack))
            .mapToInt(entity -> entity.getItem().getCount())
            .sum();
    }

    static int count(final ServerPlayer player, final ItemStack stack) {
        int count = 0;
        for (final ItemStack inventoryStack : player.getInventory()) {
            if (ItemStack.isSameItemSameComponents(inventoryStack, stack)) {
                count += inventoryStack.getCount();
            }
        }
        return count;
    }

    static ItemStack wrench() {
        final Item wrench = com.refinedmods.refinedstorage.common.content.Items.INSTANCE.getWrench();
        return new ItemStack(wrench);
    }
}

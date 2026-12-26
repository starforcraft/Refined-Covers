package com.ultramega.refinedcovers.common.cover;

import com.ultramega.refinedcovers.common.registry.Items;
import com.ultramega.refinedcovers.common.registry.Tags;

import com.refinedmods.refinedstorage.common.Platform;
import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.networking.CableConnections;
import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalBlock;
import com.refinedmods.refinedstorage.common.util.PlatformUtil;
import com.refinedmods.refinedstorage.common.util.ServerListener;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createTranslation;

public final class CoverManager {
    private static final Direction[] SIDES = Direction.values();

    private CoverManager() {
    }

    @Nullable
    public static AbstractCableLikeBlockEntity<?> getCoverable(final BlockGetter level, final BlockPos pos) {
        return level.getBlockState(pos).is(Tags.COVERABLE) && level.getBlockEntity(pos) instanceof AbstractCableLikeBlockEntity<?> blockEntity
            ? blockEntity
            : null;
    }

    public static Covers getCovers(final AbstractCableLikeBlockEntity<?> blockEntity) {
        return ((CoverableBlockEntity) blockEntity).refinedcovers$getCovers();
    }

    public static Covers getCovers(final BlockGetter level, final BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CoverableBlockEntity blockEntity
            ? blockEntity.refinedcovers$getCovers()
            : Covers.EMPTY;
    }

    /**
     * A side can only be closed off if nothing goes through it already.
     */
    public static boolean canPlace(final AbstractCableLikeBlockEntity<?> blockEntity,
                                   final Direction side,
                                   final Cover cover) {
        return !getCovers(blockEntity).has(side)
            && CoverBlocks.isValid(cover.block())
            && (!cover.isSolid() || canClose(blockEntity, side));
    }

    private static boolean canClose(final AbstractCableLikeBlockEntity<?> blockEntity, final Direction side) {
        return AbstractDirectionalBlock.tryExtractDirection(blockEntity.getBlockState()) != side
            && !blockEntity.getConnections().isConnected(side);
    }

    public static void setCover(final ServerLevel level,
                                final AbstractCableLikeBlockEntity<?> blockEntity,
                                final Direction side,
                                @Nullable final Cover cover) {
        final BlockPos pos = blockEntity.getBlockPos();
        final Covers oldCovers = getCovers(blockEntity);
        final Covers newCovers = oldCovers.with(side, cover);
        ((CoverableBlockEntity) blockEntity).refinedcovers$setCovers(newCovers);
        // Updating the network means that every device in it is visited again, so only do it if there is something that could be connected or disconnected.
        if (oldCovers.isBlocked(side) != newCovers.isBlocked(side) && hasNetworkNode(level, pos, side)) {
            blockEntity.getContainerProvider().update(level);
        }
        blockEntity.updateConnections();
        PlatformUtil.sendBlockUpdateToClient(level, pos);
        // Update the connections of the neighbors, and pop off torches and the like if they lost their support.
        blockEntity.getBlockState().updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
    }

    private static boolean hasNetworkNode(final Level level, final BlockPos pos, final Direction side) {
        return Platform.INSTANCE.getContainerProvider(level, pos.relative(side), side.getOpposite()) != null;
    }

    /**
     * Commands and other mods place a block first, and only load its data afterward. By then, the neighbors have
     * already connected to it. The connections are refreshed once the queue runs, as only then all blocks are placed
     * and have joined their network.
     */
    public static void onLoadedIntoLevel(final ServerLevel level,
                                         final AbstractCableLikeBlockEntity<?> blockEntity,
                                         final Covers oldCovers,
                                         final boolean inNetwork) {
        ServerListener.queue(_ -> {
            if (blockEntity.isRemoved()) {
                return;
            }
            final Covers covers = getCovers(blockEntity);
            if (inNetwork && !covers.hasSameBlockedSides(oldCovers)) {
                blockEntity.getContainerProvider().update(level);
            }
            refreshConnections(level, blockEntity);
            refreshNeighbors(level, blockEntity.getBlockPos(), oldCovers, covers);
        });
    }

    /**
     * The covers were already there when the block entity was added, so its own connections are up to date.
     */
    public static void onAddedToLevel(final ServerLevel level, final AbstractCableLikeBlockEntity<?> blockEntity) {
        final Covers covers = getCovers(blockEntity);
        if (covers.isAnyBlocked()) {
            ServerListener.queue(_ -> {
                if (!blockEntity.isRemoved()) {
                    refreshNeighbors(level, blockEntity.getBlockPos(), Covers.EMPTY, covers);
                }
            });
        }
    }

    private static void refreshNeighbors(final ServerLevel level,
                                         final BlockPos pos,
                                         final Covers oldCovers,
                                         final Covers covers) {
        for (final Direction side : SIDES) {
            final boolean blocked = covers.isBlocked(side);
            if ((blocked || oldCovers.isBlocked(side))
                && getLoadedBlockEntity(level, pos.relative(side)) instanceof AbstractCableLikeBlockEntity<?> neighbor
                && neighbor.getConnections().isConnected(side.getOpposite()) == blocked) {
                refreshConnections(level, neighbor);
            }
        }
    }

    // Never wait for a chunk that is still loading
    @Nullable
    private static BlockEntity getLoadedBlockEntity(final ServerLevel level, final BlockPos pos) {
        final LevelChunk chunk = level.getChunkSource().getChunkNow(
            SectionPos.blockToSectionCoord(pos.getX()),
            SectionPos.blockToSectionCoord(pos.getZ())
        );
        return chunk == null ? null : chunk.getBlockEntity(pos);
    }

    private static void refreshConnections(final ServerLevel level, final AbstractCableLikeBlockEntity<?> blockEntity) {
        final CableConnections oldConnections = blockEntity.getConnections();
        blockEntity.updateConnections();
        if (!blockEntity.getConnections().equals(oldConnections)) {
            PlatformUtil.sendBlockUpdateToClient(level, blockEntity.getBlockPos());
        }
    }

    @Nullable
    public static Direction getHitCover(final AbstractCableLikeBlockEntity<?> blockEntity,
                                        final BlockHitResult hitResult) {
        final Covers covers = getCovers(blockEntity);
        if (covers.isEmpty()) {
            return null;
        }
        final BlockState state = blockEntity.getBlockState();
        final Vec3 location = hitResult.getLocation().subtract(Vec3.atLowerCornerOf(blockEntity.getBlockPos()));
        // In a corner, two covers overlap each other. Use the one that the player is looking at.
        if (isHit(state, covers, hitResult.getDirection(), location)) {
            return hitResult.getDirection();
        }
        for (final Direction side : SIDES) {
            if (isHit(state, covers, side, location)) {
                return side;
            }
        }
        return null;
    }

    private static boolean isHit(final BlockState state,
                                 final Covers covers,
                                 final Direction side,
                                 final Vec3 location) {
        final Cover cover = covers.get(side);
        return cover != null && CoverShapes.isOnCover(cover, side, CoverShapes.getHoleBorder(state, side), location);
    }

    public static boolean takeCover(final ServerLevel level,
                                    final AbstractCableLikeBlockEntity<?> blockEntity,
                                    final Direction side,
                                    final ServerPlayer player) {
        final Cover cover = getCovers(blockEntity).get(side);
        if (cover == null) {
            return false;
        }
        final ItemStack stack = createStack(cover);
        if (!blockEntity.getContainerProvider().canBuild(player)) {
            RefinedStorageApi.INSTANCE.sendNoPermissionMessage(player, createTranslation("misc", "no_permission.build.dismantle", stack.getHoverName()));
            return false;
        }
        setCover(level, blockEntity, side, null);
        player.getInventory().placeItemBackInInventory(stack);
        return true;
    }

    public static void dropCovers(final Level level, final BlockPos pos, final CoverableBlockEntity blockEntity) {
        final Covers covers = blockEntity.refinedcovers$getCovers();
        if (covers.isEmpty()) {
            return;
        }
        blockEntity.refinedcovers$setCovers(Covers.EMPTY);
        for (final Cover cover : covers.toMap().values()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), createStack(cover));
        }
    }

    private static ItemStack createStack(final Cover cover) {
        return Items.INSTANCE.getCover(cover.type()).createStack(cover.block());
    }
}

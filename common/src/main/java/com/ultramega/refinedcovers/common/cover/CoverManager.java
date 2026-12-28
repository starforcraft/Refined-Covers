package com.ultramega.refinedcovers.common.cover;

import com.ultramega.refinedcovers.common.registry.Items;
import com.ultramega.refinedcovers.common.registry.Tags;

import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.api.networking.CableAttachment;
import com.refinedmods.refinedstorage.common.networking.CableConnections;
import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalBlock;
import com.refinedmods.refinedstorage.common.util.PlatformUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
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
        return getAttachment(blockEntity).getCovers();
    }

    public static Covers getCovers(final BlockGetter level, final BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AbstractCableLikeBlockEntity<?> blockEntity
            ? getCovers(blockEntity)
            : Covers.EMPTY;
    }

    public static CoverAttachment getAttachment(final AbstractCableLikeBlockEntity<?> blockEntity) {
        for (final CableAttachment<?> attachment : blockEntity.getAttachments()) {
            if (attachment instanceof CoverAttachment coverAttachment) {
                return coverAttachment;
            }
        }
        throw new IllegalStateException("No covers can be attached to " + blockEntity);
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

    public static void setCover(final AbstractCableLikeBlockEntity<?> blockEntity,
                                final Direction side,
                                @Nullable final Cover cover) {
        final CoverAttachment attachment = getAttachment(blockEntity);
        attachment.setCovers(attachment.getCovers().with(side, cover));
    }

    /**
     * Updates which connections the block and its neighbors show, but not the network.
     */
    static void refreshConnections(final ServerLevel level, final AbstractCableLikeBlockEntity<?> blockEntity) {
        final CableConnections oldConnections = blockEntity.getConnections();
        blockEntity.updateConnections();
        blockEntity.getBlockState().updateNeighbourShapes(level, blockEntity.getBlockPos(), Block.UPDATE_ALL);
        if (!blockEntity.getConnections().equals(oldConnections)) {
            PlatformUtil.sendBlockUpdateToClient(level, blockEntity.getBlockPos());
        }
    }

    /**
     * @return true if a neighbor still shows a connection that goes through a cover
     */
    static boolean isNeighborConnectedThroughCover(final ServerLevel level, final AbstractCableLikeBlockEntity<?> blockEntity) {
        final Covers covers = getCovers(blockEntity);
        for (final Direction side : SIDES) {
            if (covers.isBlocked(side)
                && getLoadedBlockEntity(level, blockEntity.getBlockPos().relative(side)) instanceof AbstractCableLikeBlockEntity<?> neighbor
                && neighbor.getConnections().isConnected(side.getOpposite())) {
                return true;
            }
        }
        return false;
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

    public static boolean takeCover(final AbstractCableLikeBlockEntity<?> blockEntity,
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
        setCover(blockEntity, side, null);
        player.getInventory().placeItemBackInInventory(stack);
        return true;
    }

    static ItemStack createStack(final Cover cover) {
        return Items.INSTANCE.getCover(cover.type()).createStack(cover.block());
    }
}

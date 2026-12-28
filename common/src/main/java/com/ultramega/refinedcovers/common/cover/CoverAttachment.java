package com.ultramega.refinedcovers.common.cover;

import com.refinedmods.refinedstorage.common.api.networking.CableAttachment;
import com.refinedmods.refinedstorage.common.api.networking.CableAttachmentContext;
import com.refinedmods.refinedstorage.common.api.networking.CableAttachmentType;
import com.refinedmods.refinedstorage.common.content.Sounds;
import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;
import com.refinedmods.refinedstorage.common.util.ServerListener;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Attaches the covers to the cables and devices of Refined Storage.
 * The covers are immutable, as they are also read by the threads that build the chunk meshes.
 */
public final class CoverAttachment implements CableAttachment<Covers> {
    private static final String TAG_ATTACHMENTS = "attachments";

    private final CableAttachmentContext context;
    private final AbstractCableLikeBlockEntity<?> blockEntity;
    private Covers covers = Covers.EMPTY;
    @Nullable
    private CoveredShape coveredShape;

    public CoverAttachment(final CableAttachmentContext context) {
        this.context = context;
        this.blockEntity = (AbstractCableLikeBlockEntity<?>) context.getBlockEntity();
    }

    public Covers getCovers() {
        return this.covers;
    }

    public void setCovers(final Covers covers) {
        this.covers = covers;
        this.context.markChanged();
    }

    public static boolean hasSavedCovers(final CompoundTag tag) {
        return tag.getCompoundOrEmpty(TAG_ATTACHMENTS).contains(Covers.ID.toString());
    }

    /**
     * Mirrors and rotates the covers in the saved data of a block entity.
     */
    public static void transformSavedCovers(final CompoundTag tag, final Mirror mirror, final Rotation rotation) {
        tag.getCompound(TAG_ATTACHMENTS).ifPresent(attachments -> attachments.read(Covers.ID.toString(), Covers.CODEC).ifPresent(
            covers -> attachments.store(Covers.ID.toString(), Covers.CODEC, covers.transform(mirror, rotation))
        ));
    }

    @Override
    public CableAttachmentType<Covers> getType() {
        return CoverAttachmentType.INSTANCE;
    }

    @Override
    @Nullable
    public Covers getData() {
        return this.covers.isEmpty() ? null : this.covers;
    }

    /**
     * Commands and other mods place a block first, and only load its data afterward. By then, the neighbors have
     * already connected to it, and the data contains the connections of the old position. This is updated once the
     * queue runs, as only then all blocks are placed.
     */
    @Override
    public void load(@Nullable final Covers data) {
        final Covers oldCovers = this.covers;
        this.covers = data == null ? Covers.EMPTY : data;
        if (this.blockEntity.getLevel() instanceof ServerLevel serverLevel) {
            // A block that was just placed only joins a network afterward, so there's no need to scan the whole network
            final boolean updateNetwork = this.blockEntity.getNetworkForItem() != null && !this.covers.hasSameBlockedSides(oldCovers);
            ServerListener.queue(_ -> {
                if (this.blockEntity.isRemoved()) {
                    return;
                }
                if (updateNetwork) {
                    this.context.markChanged();
                } else {
                    CoverManager.refreshConnections(serverLevel, this.blockEntity);
                }
            });
        }
    }

    /**
     * Other mods can place a block first, and only replace its block entity afterward. By then, the neighbors have
     * already connected to it. They are checked once the queue runs, as only then the block entity is in the level.
     */
    @Override
    public void setLevel(final Level level) {
        if (level instanceof ServerLevel serverLevel && this.covers.isAnyBlocked()) {
            ServerListener.queue(_ -> {
                if (!this.blockEntity.isRemoved() && CoverManager.isNeighborConnectedThroughCover(serverLevel, this.blockEntity)) {
                    CoverManager.refreshConnections(serverLevel, this.blockEntity);
                }
            });
        }
    }

    @Override
    public boolean isConnectionBlocked(final Direction direction) {
        return this.covers.isBlocked(direction);
    }

    @Override
    public VoxelShape addToShape(final BlockState state, final VoxelShape shape) {
        final Covers currentCovers = this.covers;
        if (currentCovers.isEmpty()) {
            return shape;
        }
        final CoveredShape cached = this.coveredShape;
        if (cached != null && cached.shape() == shape && cached.covers() == currentCovers) {
            return cached.result();
        }
        final VoxelShape result = CoverShapes.addCovers(state, shape, currentCovers);
        this.coveredShape = new CoveredShape(shape, currentCovers, result);
        return result;
    }

    @Override
    public BlockState getAppearance(final BlockState state, final Direction side, @Nullable final BlockPos queryPos) {
        final Cover cover = CoverAppearance.getVisibleCover(this.covers, this.blockEntity.getBlockPos(), side, queryPos);
        return cover == null ? state : cover.state();
    }

    @Override
    public void transform(final Mirror mirror, final Rotation rotation) {
        this.covers = this.covers.transform(mirror, rotation);
    }

    @Override
    public boolean useWrench(final ServerPlayer player, final BlockHitResult hitResult) {
        final Direction side = CoverManager.getHitCover(this.blockEntity, hitResult);
        if (side == null) {
            return false;
        }
        if (CoverManager.takeCover(this.blockEntity, side, player)) {
            player.level().playSound(null, hitResult.getBlockPos(), Sounds.INSTANCE.getWrench(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return true;
    }

    @Override
    public List<ItemStack> getDrops() {
        return this.covers.toMap().values().stream().map(CoverManager::createStack).toList();
    }
}

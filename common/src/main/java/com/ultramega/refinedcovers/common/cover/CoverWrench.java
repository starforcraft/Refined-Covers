package com.ultramega.refinedcovers.common.cover;

import com.ultramega.refinedcovers.common.registry.Tags;

import com.refinedmods.refinedstorage.common.content.Sounds;
import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;

import java.util.Optional;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

public final class CoverWrench {
    private CoverWrench() {
    }

    /**
     * Takes the cover that was clicked on.
     *
     * @param original what Refined Storage does with the wrench if no cover was clicked on
     */
    public static Optional<InteractionResult> use(final Level level,
                                                  final BlockHitResult hitResult,
                                                  final Player player,
                                                  final InteractionHand hand,
                                                  final Supplier<Optional<InteractionResult>> original) {
        final BlockPos pos = hitResult.getBlockPos();
        if (!(level instanceof ServerLevel serverLevel)
            || !(player instanceof ServerPlayer serverPlayer)
            || !player.getItemInHand(hand).is(Tags.WRENCH)
            || player.isSpectator()
            || !level.mayInteract(player, pos)
            || !(level.getBlockEntity(pos) instanceof AbstractCableLikeBlockEntity<?> blockEntity)
            || CoverManager.getCovers(blockEntity).isEmpty()) {
            return original.get();
        }
        final Direction side = CoverManager.getHitCover(blockEntity, hitResult);
        if (side != null) {
            if (CoverManager.takeCover(serverLevel, blockEntity, side, serverPlayer)) {
                level.playSound(null, pos, Sounds.INSTANCE.getWrench(), SoundSource.BLOCKS, 1.0F, 1.0F);
            }
            return Optional.of(InteractionResult.SUCCESS);
        }
        return player.isCrouching() ? dismantle(level, blockEntity, original) : original.get();
    }

    // Dismantled devices keep their data, but the covers are dropped, so they can't be part of it
    private static Optional<InteractionResult> dismantle(final Level level,
                                                         final AbstractCableLikeBlockEntity<?> blockEntity,
                                                         final Supplier<Optional<InteractionResult>> original) {
        final CoverableBlockEntity coverable = (CoverableBlockEntity) blockEntity;
        final Covers covers = coverable.refinedcovers$getCovers();
        coverable.refinedcovers$setCovers(Covers.EMPTY);
        final Optional<InteractionResult> result = original.get();
        coverable.refinedcovers$setCovers(covers);
        if (blockEntity.isRemoved()) {
            CoverManager.dropCovers(level, blockEntity.getBlockPos(), coverable);
        }
        return result;
    }
}

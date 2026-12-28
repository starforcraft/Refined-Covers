package com.ultramega.refinedcovers.common.cover;

import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import org.jspecify.annotations.Nullable;

/**
 * Where a cover is placed when a player clicks on a block. Also used by the preview, so it always shows what a click would do.
 *
 * @param blockEntity the block entity that the cover is attached to
 * @param side        the side that the cover is placed on
 * @param cover       the cover
 */
public record CoverPlacement(AbstractCableLikeBlockEntity<?> blockEntity, Direction side, Cover cover) {
    /**
     * @param level       the level
     * @param clickedPos  the position of the block that is clicked
     * @param clickedSide the side of the block that is clicked
     * @param cover       the cover
     * @return the placement, or null if the cover can't be placed there
     */
    @Nullable
    public static CoverPlacement find(final BlockGetter level,
                                      final BlockPos clickedPos,
                                      final Direction clickedSide,
                                      final Cover cover) {
        final CoverPlacement placement = create(level, clickedPos, clickedSide, cover);
        if (placement != null) {
            return placement;
        }
        // The outside of a cable is hard to reach: also support clicking on the block that is next to it.
        return create(level, clickedPos.relative(clickedSide), clickedSide.getOpposite(), cover);
    }

    @Nullable
    private static CoverPlacement create(final BlockGetter level,
                                         final BlockPos pos,
                                         final Direction side,
                                         final Cover cover) {
        final AbstractCableLikeBlockEntity<?> blockEntity = CoverManager.getCoverable(level, pos);
        return blockEntity != null && CoverManager.canPlace(blockEntity, side, cover)
            ? new CoverPlacement(blockEntity, side, cover)
            : null;
    }

    public BlockPos pos() {
        return this.blockEntity.getBlockPos();
    }

    /**
     * Doesn't include the permissions of the network, as only the server knows them.
     */
    public boolean isAllowed(final Player player, final ItemStack stack) {
        return player.level().mayInteract(player, this.pos()) && player.mayUseItemAt(this.pos(), this.side, stack);
    }
}

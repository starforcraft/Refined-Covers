package com.ultramega.refinedcovers.common.cover;

import com.ultramega.refinedcovers.common.registry.Tags;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public final class CoverBlocks {
    private CoverBlocks() {
    }

    /**
     * Only full blocks that are drawn with a regular block model are supported.
     */
    public static boolean isValid(final Block block) {
        final BlockState state = block.defaultBlockState();
        return state.getRenderShape() == RenderShape.MODEL
            && !(block instanceof EntityBlock)
            && !block.hasDynamicShape()
            && !state.is(Tags.NOT_USABLE_AS_COVER)
            && Block.isShapeFullBlock(state.getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }

    @Nullable
    public static Block getFromStack(final ItemStack stack) {
        return stack.getItem() instanceof BlockItem blockItem && isValid(blockItem.getBlock())
            ? blockItem.getBlock()
            : null;
    }
}

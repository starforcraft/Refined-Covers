package com.ultramega.refinedcovers.common.mixin;

import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.CoverShapes;
import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.common.cover.HoleBorderProvider;

import com.refinedmods.refinedstorage.common.support.AbstractDirectionalBlock;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalCableBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AbstractDirectionalCableBlock.class)
public abstract class AbstractDirectionalCableBlockMixin extends AbstractDirectionalBlock<Direction> implements HoleBorderProvider {
    @Unique
    private int refinedcovers$facingHoleBorder;

    protected AbstractDirectionalCableBlockMixin(final Properties properties) {
        super(properties);
    }

    @Shadow
    protected abstract VoxelShape getExtensionShape(Direction direction);

    @Override
    public int refinedcovers$getFacingHoleBorder() {
        if (this.refinedcovers$facingHoleBorder == 0) {
            this.refinedcovers$facingHoleBorder = CoverShapes.calculateHoleBorder(this.getExtensionShape(Direction.NORTH));
        }
        return this.refinedcovers$facingHoleBorder;
    }

    // Skips the sides that are closed off
    @Override
    protected BlockState getRotatedBlockState(final BlockState state, final Level level, final BlockPos pos) {
        final Covers covers = CoverManager.getCovers(level, pos);
        BlockState rotated = super.getRotatedBlockState(state, level, pos);
        while (rotated != state && covers.isBlocked(rotated.getValue(this.getDirectionType().getProperty()))) {
            rotated = super.getRotatedBlockState(rotated, level, pos);
        }
        return rotated;
    }
}

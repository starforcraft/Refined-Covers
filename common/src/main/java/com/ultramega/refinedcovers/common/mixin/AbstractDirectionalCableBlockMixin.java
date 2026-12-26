package com.ultramega.refinedcovers.common.mixin;

import com.ultramega.refinedcovers.common.cover.CoverShapes;
import com.ultramega.refinedcovers.common.cover.HoleBorderProvider;

import com.refinedmods.refinedstorage.common.support.AbstractDirectionalCableBlock;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(AbstractDirectionalCableBlock.class)
public abstract class AbstractDirectionalCableBlockMixin implements HoleBorderProvider {
    @Unique
    private int refinedcovers$facingHoleBorder;

    @Shadow
    protected abstract VoxelShape getExtensionShape(Direction direction);

    @Override
    public int refinedcovers$getFacingHoleBorder() {
        if (this.refinedcovers$facingHoleBorder == 0) {
            this.refinedcovers$facingHoleBorder = CoverShapes.calculateHoleBorder(this.getExtensionShape(Direction.NORTH));
        }
        return this.refinedcovers$facingHoleBorder;
    }
}

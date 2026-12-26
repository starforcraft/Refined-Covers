package com.ultramega.refinedcovers.common.mixin;

import com.ultramega.refinedcovers.common.cover.CoverableBlockEntity;
import com.ultramega.refinedcovers.common.cover.Covers;

import com.refinedmods.refinedstorage.common.support.AbstractDirectionalBlock;
import com.refinedmods.refinedstorage.common.support.direction.DirectionType;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractDirectionalBlock.class)
public abstract class AbstractDirectionalBlockMixin<T extends Enum<T> & StringRepresentable> {
    @Shadow
    protected abstract DirectionType<T> getDirectionType();

    @ModifyReturnValue(method = "getRotatedBlockState", at = @At("RETURN"))
    private BlockState refinedcovers$skipBlockedSides(final BlockState original,
                                                      final BlockState state,
                                                      final Level level,
                                                      final BlockPos pos) {
        if (!(level.getBlockEntity(pos) instanceof CoverableBlockEntity coverable)) {
            return original;
        }
        final Covers covers = coverable.refinedcovers$getCovers();
        if (!covers.isAnyBlocked()) {
            return original;
        }
        final DirectionType<T> directionType = this.getDirectionType();
        final EnumProperty<T> property = directionType.getProperty();
        BlockState rotated = original;
        while (!rotated.equals(state)) {
            final Direction facing = AbstractDirectionalBlock.tryExtractDirection(rotated);
            if (facing == null || !covers.isBlocked(facing)) {
                return rotated;
            }
            rotated = rotated.setValue(property, directionType.cycle(rotated.getValue(property)));
        }
        return state;
    }
}

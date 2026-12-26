package com.ultramega.refinedcovers.common.mixin;

import com.ultramega.refinedcovers.common.cover.CoverableBlockEntity;

import com.refinedmods.refinedstorage.common.networking.CableBlock;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalCableBlock;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({CableBlock.class, AbstractDirectionalCableBlock.class})
public abstract class CableLikeBlockShapeMixin {
    @ModifyReturnValue(method = "getShape", at = @At("RETURN"))
    private VoxelShape refinedcovers$addCovers(final VoxelShape original,
                                               final BlockState state,
                                               final BlockGetter world,
                                               final BlockPos pos,
                                               final CollisionContext context,
                                               @Local(name = "blockEntity") @Nullable final BlockEntity blockEntity) {
        return blockEntity instanceof CoverableBlockEntity coverable
            ? coverable.refinedcovers$addCoversTo(state, original)
            : original;
    }
}

package com.ultramega.refinedcovers.common.mixin;

import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.CoverableBlockEntity;

import com.refinedmods.refinedstorage.common.support.AbstractBaseBlock;
import com.refinedmods.refinedstorage.common.support.AbstractCableLikeBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractBaseBlock.class)
public abstract class AbstractBaseBlockMixin {
    @Inject(method = "dismantleOrRotate", at = @At("HEAD"), cancellable = true)
    private void refinedcovers$takeCover(final BlockState state,
                                         final Level level,
                                         final BlockHitResult hitResult,
                                         final ServerPlayer player,
                                         final CallbackInfoReturnable<Boolean> cir) {
        if (level instanceof ServerLevel serverLevel
            && level.getBlockEntity(hitResult.getBlockPos()) instanceof AbstractCableLikeBlockEntity<?> blockEntity) {
            final Direction side = CoverManager.getHitCover(blockEntity, hitResult);
            if (side != null) {
                cir.setReturnValue(CoverManager.takeCover(serverLevel, blockEntity, side, player));
            }
        }
    }

    // Dismantling removes the block entity before it can drop anything itself
    @Inject(
        method = "dismantle",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;removeBlockEntity(Lnet/minecraft/core/BlockPos;)V"
        )
    )
    private void refinedcovers$dropCovers(final BlockState state,
                                          final Level level,
                                          final BlockHitResult hitResult,
                                          final ServerPlayer player,
                                          final CallbackInfoReturnable<Boolean> cir) {
        final BlockPos pos = hitResult.getBlockPos();
        if (level.getBlockEntity(pos) instanceof CoverableBlockEntity coverable) {
            CoverManager.dropCovers(level, pos, coverable);
        }
    }
}

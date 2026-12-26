package com.ultramega.refinedcovers.fabric.mixin;

import com.ultramega.refinedcovers.fabric.render.CoverEmitter;
import com.ultramega.refinedcovers.fabric.render.CoveredRenderData;

import java.util.function.Predicate;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.refinedmods.refinedstorage.fabric.networking.CableBlockStateModel")
public abstract class CableBlockStateModelMixin {
    @ModifyExpressionValue(
        method = "emitQuads",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/block/BlockAndTintGetter;getBlockEntityRenderData("
                + "Lnet/minecraft/core/BlockPos;)Ljava/lang/Object;"
        )
    )
    @Nullable
    private Object refinedcovers$unwrapRenderData(@Nullable final Object original) {
        return CoveredRenderData.unwrap(original);
    }

    @Inject(method = "emitQuads", at = @At("RETURN"))
    private void refinedcovers$addCovers(final QuadEmitter emitter,
                                         final BlockAndTintGetter level,
                                         final BlockPos pos,
                                         final BlockState state,
                                         final RandomSource random,
                                         final Predicate<@Nullable Direction> cullTest,
                                         final CallbackInfo ci) {
        CoverEmitter.emitCovers(emitter, level, pos, state, cullTest);
    }
}

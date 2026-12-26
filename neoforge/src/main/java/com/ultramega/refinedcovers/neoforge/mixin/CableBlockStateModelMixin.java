package com.ultramega.refinedcovers.neoforge.mixin;

import com.ultramega.refinedcovers.common.render.CoverRenderer;

import java.util.List;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.refinedmods.refinedstorage.neoforge.networking.CableBlockStateModel")
public abstract class CableBlockStateModelMixin {
    @Inject(
        method = "collectParts(Lnet/minecraft/client/renderer/block/BlockAndTintGetter;"
            + "Lnet/minecraft/core/BlockPos;"
            + "Lnet/minecraft/world/level/block/state/BlockState;"
            + "Lnet/minecraft/util/RandomSource;"
            + "Ljava/util/List;)V",
        at = @At("RETURN")
    )
    private void refinedcovers$addCovers(final BlockAndTintGetter level,
                                         final BlockPos pos,
                                         final BlockState state,
                                         final RandomSource random,
                                         final List<BlockStateModelPart> parts,
                                         final CallbackInfo ci) {
        CoverRenderer.collectParts(level, pos, state, parts::add);
    }
}

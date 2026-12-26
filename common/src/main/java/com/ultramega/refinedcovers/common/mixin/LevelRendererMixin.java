package com.ultramega.refinedcovers.common.mixin;

import com.ultramega.refinedcovers.common.render.CoverRenderer;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.state.level.BlockBreakingRenderState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Shadow
    @Nullable
    private ClientLevel level;

    @ModifyArg(
        method = "submitBlockDestroyAnimation",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitBreakingBlockModel("
                + "Lcom/mojang/blaze3d/vertex/PoseStack;"
                + "Lnet/minecraft/client/renderer/block/dispatch/BlockStateModel;"
                + "JI)V"
        )
    )
    private BlockStateModel refinedcovers$addCovers(final BlockStateModel model,
                                                    @Local final BlockBreakingRenderState state) {
        return this.level == null
            ? model
            : CoverRenderer.getBreakingModel(model, this.level, state.blockPos(), state.blockState());
    }
}

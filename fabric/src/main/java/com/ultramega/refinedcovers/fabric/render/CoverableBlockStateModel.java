package com.ultramega.refinedcovers.fabric.render;

import com.refinedmods.refinedstorage.common.networking.CableBlock;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalCableBlock;

import java.util.function.Predicate;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

public final class CoverableBlockStateModel extends WrapperBlockStateModel {
    private CoverableBlockStateModel(final BlockStateModel wrapped) {
        super(wrapped);
    }

    public static void wrapModels(final ModelLoadingPlugin.Context pluginContext) {
        pluginContext.modifyBlockModelAfterBake().register((model, context) ->
            context.state().getBlock() instanceof CableBlock || context.state().getBlock() instanceof AbstractDirectionalCableBlock
                ? new CoverableBlockStateModel(model)
                : model);
    }

    @Override
    public void emitQuads(final QuadEmitter emitter,
                          final BlockAndTintGetter level,
                          final BlockPos pos,
                          final BlockState state,
                          final RandomSource random,
                          final Predicate<@Nullable Direction> cullTest) {
        super.emitQuads(emitter, level, pos, state, random, cullTest);
        CoverEmitter.emitCovers(emitter, level, pos, state, cullTest);
    }

    // The covers depend on the position, so the model can't be shared
    @Override
    @Nullable
    public Object createGeometryKey(final BlockAndTintGetter level,
                                    final BlockPos pos,
                                    final BlockState state,
                                    final RandomSource random) {
        return null;
    }
}

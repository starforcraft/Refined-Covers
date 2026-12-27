package com.ultramega.refinedcovers.neoforge.render;

import com.ultramega.refinedcovers.common.render.CoverRenderer;

import com.refinedmods.refinedstorage.common.networking.CableBlock;
import com.refinedmods.refinedstorage.common.support.AbstractDirectionalCableBlock;

import java.util.List;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;

public final class CoverableBlockStateModel extends DelegateBlockStateModel {
    private CoverableBlockStateModel(final BlockStateModel delegate) {
        super(delegate);
    }

    public static void wrapModels(final ModelEvent.ModifyBakingResult event) {
        event.getBakingResult().blockStateModels().replaceAll((state, model) ->
            state.getBlock() instanceof CableBlock || state.getBlock() instanceof AbstractDirectionalCableBlock
                ? new CoverableBlockStateModel(model)
                : model);
    }

    @Override
    public void collectParts(final BlockAndTintGetter level,
                             final BlockPos pos,
                             final BlockState state,
                             final RandomSource random,
                             final List<BlockStateModelPart> parts) {
        super.collectParts(level, pos, state, random, parts);
        CoverRenderer.collectParts(level, pos, state, parts::add);
    }
}

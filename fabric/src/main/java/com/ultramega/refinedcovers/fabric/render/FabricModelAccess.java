package com.ultramega.refinedcovers.fabric.render;

import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.common.render.AbstractCoverView;
import com.ultramega.refinedcovers.common.render.ModelAccess;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableMesh;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.sprite.SpriteFinder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

public final class FabricModelAccess implements ModelAccess {
    @Override
    public Covers getCovers(final BlockAndTintGetter level, final BlockPos pos) {
        return CoveredRenderData.getCovers(level, pos);
    }

    @Override
    public AbstractCoverView createView(final BlockAndTintGetter level,
                                        final BlockPos pos,
                                        final Direction side,
                                        final BlockState state) {
        return new FabricCoverView(level, pos, side, state);
    }

    @Override
    @Nullable
    public Object createGeometryKey(final BlockStateModel model,
                                    final BlockAndTintGetter level,
                                    final BlockPos pos,
                                    final BlockState state,
                                    final RandomSource random) {
        return model.createGeometryKey(level, pos, state, random);
    }

    @Override
    public List<BakedQuad> getQuads(final BlockStateModel model,
                                    final BlockAndTintGetter level,
                                    final BlockPos pos,
                                    final BlockState state,
                                    final RandomSource random) {
        final MutableMesh mesh = Renderer.get().mutableMesh();
        model.emitQuads(mesh.emitter(), level, pos, state, random, direction -> false);
        final SpriteFinder spriteFinder = Minecraft.getInstance()
            .getAtlasManager()
            .getAtlasOrThrow(AtlasIds.BLOCKS)
            .spriteFinder();
        final List<BakedQuad> quads = new ArrayList<>();
        mesh.forEach(quad -> quads.add(quad.toBakedQuad(spriteFinder.find(quad))));
        return quads;
    }

    @Override
    public BakedQuad createQuad(final Material.Baked material,
                                final Direction direction,
                                final List<Vector3fc> positions,
                                final long[] packedUvs) {
        return createQuad(
            direction,
            positions,
            packedUvs,
            BakedQuad.MaterialInfo.of(material, material.sprite().contents().transparency(), -1, true, 0)
        );
    }

    private static BakedQuad createQuad(final Direction direction,
                                        final List<Vector3fc> positions,
                                        final long[] packedUvs,
                                        final BakedQuad.MaterialInfo materialInfo) {
        return new BakedQuad(
            positions.get(0),
            positions.get(1),
            positions.get(2),
            positions.get(3),
            packedUvs[0],
            packedUvs[1],
            packedUvs[2],
            packedUvs[3],
            direction,
            materialInfo
        );
    }

    @Override
    public BakedQuad copyQuad(final BakedQuad quad,
                              final List<Vector3fc> positions,
                              final long[] packedUvs,
                              final int tintIndex) {
        final BakedQuad.MaterialInfo info = quad.materialInfo();
        return createQuad(
            quad.direction(),
            positions,
            packedUvs,
            info.tintIndex() == tintIndex ? info : new BakedQuad.MaterialInfo(
                info.sprite(),
                info.layer(),
                info.itemRenderType(),
                tintIndex,
                info.shade(),
                info.lightEmission()
            )
        );
    }

    @Override
    public BlockStateModel withContext(final BlockStateModel model,
                                       final BlockAndTintGetter level,
                                       final BlockPos pos,
                                       final BlockState state) {
        return new ContextBlockStateModel(model, level, pos, state);
    }

    private static class ContextBlockStateModel extends WrapperBlockStateModel {
        private final BlockAndTintGetter level;
        private final BlockPos pos;
        private final BlockState state;

        private ContextBlockStateModel(final BlockStateModel wrapped,
                                       final BlockAndTintGetter level,
                                       final BlockPos pos,
                                       final BlockState state) {
            super(wrapped);
            this.level = level;
            this.pos = pos;
            this.state = state;
        }

        @Override
        public void emitQuads(final QuadEmitter emitter,
                              final BlockAndTintGetter ignoredLevel,
                              final BlockPos ignoredPos,
                              final BlockState ignoredState,
                              final RandomSource random,
                              final Predicate<@Nullable Direction> cullTest) {
            this.wrapped.emitQuads(emitter, this.level, this.pos, this.state, random, cullTest);
        }
    }
}

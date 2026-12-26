package com.ultramega.refinedcovers.neoforge.render;

import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.common.render.AbstractCoverView;
import com.ultramega.refinedcovers.common.render.ModelAccess;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

public final class NeoForgeModelAccess implements ModelAccess {
    private static final Direction[] DIRECTIONS = Direction.values();

    @Override
    public Covers getCovers(final BlockAndTintGetter level, final BlockPos pos) {
        return CoverModelProperties.getCovers(level, pos);
    }

    @Override
    public AbstractCoverView createView(final BlockAndTintGetter level,
                                        final BlockPos pos,
                                        final Direction side,
                                        final BlockState state) {
        return new NeoForgeCoverView(level, pos, side, state);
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
        final List<BlockStateModelPart> parts = new ArrayList<>();
        model.collectParts(level, pos, state, random, parts);
        final List<BakedQuad> quads = new ArrayList<>();
        for (final BlockStateModelPart part : parts) {
            for (final Direction direction : DIRECTIONS) {
                quads.addAll(part.getQuads(direction));
            }
            quads.addAll(part.getQuads(null));
        }
        if (ModelBlockRenderer.forceOpaque(Minecraft.getInstance().options.cutoutLeaves().get(), state)) {
            quads.replaceAll(NeoForgeModelAccess::makeOpaque);
        }
        return quads;
    }

    private static BakedQuad makeOpaque(final BakedQuad quad) {
        final BakedQuad.MaterialInfo info = quad.materialInfo();
        return new BakedQuad(
            quad.position0(),
            quad.position1(),
            quad.position2(),
            quad.position3(),
            quad.packedUV0(),
            quad.packedUV1(),
            quad.packedUV2(),
            quad.packedUV3(),
            quad.direction(),
            copyMaterialInfo(info, ChunkSectionLayer.SOLID, info.tintIndex()),
            quad.bakedNormals(),
            quad.bakedColors()
        );
    }

    @Override
    public BakedQuad createQuad(final Material.Baked material,
                                final Direction direction,
                                final List<Vector3fc> positions,
                                final long[] packedUvs) {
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
            BakedQuad.MaterialInfo.of(material, material.sprite().contents().transparency(), -1, true, 0, true)
        );
    }

    @Override
    public BakedQuad copyQuad(final BakedQuad quad,
                              final List<Vector3fc> positions,
                              final long[] packedUvs,
                              final int tintIndex) {
        final BakedQuad.MaterialInfo info = quad.materialInfo();
        return new BakedQuad(
            positions.get(0),
            positions.get(1),
            positions.get(2),
            positions.get(3),
            packedUvs[0],
            packedUvs[1],
            packedUvs[2],
            packedUvs[3],
            quad.direction(),
            info.tintIndex() == tintIndex ? info : copyMaterialInfo(info, info.layer(), tintIndex),
            quad.bakedNormals(),
            quad.bakedColors()
        );
    }

    private static BakedQuad.MaterialInfo copyMaterialInfo(final BakedQuad.MaterialInfo info,
                                                           final ChunkSectionLayer layer,
                                                           final int tintIndex) {
        return new BakedQuad.MaterialInfo(
            info.sprite(),
            layer,
            info.itemRenderType(),
            tintIndex,
            info.shade(),
            info.lightEmission(),
            info.ambientOcclusion()
        );
    }

    @Override
    public BlockStateModel withContext(final BlockStateModel model,
                                       final BlockAndTintGetter level,
                                       final BlockPos pos,
                                       final BlockState state) {
        return new ContextBlockStateModel(model, level, pos, state);
    }

    private static class ContextBlockStateModel extends DelegateBlockStateModel {
        private final BlockAndTintGetter level;
        private final BlockPos pos;
        private final BlockState state;

        private ContextBlockStateModel(final BlockStateModel delegate,
                                       final BlockAndTintGetter level,
                                       final BlockPos pos,
                                       final BlockState state) {
            super(delegate);
            this.level = level;
            this.pos = pos;
            this.state = state;
        }

        @Override
        public void collectParts(final BlockAndTintGetter ignoredLevel,
                                 final BlockPos ignoredPos,
                                 final BlockState ignoredState,
                                 final RandomSource random,
                                 final List<BlockStateModelPart> parts) {
            this.delegate.collectParts(this.level, this.pos, this.state, random, parts);
        }
    }
}

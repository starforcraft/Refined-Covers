package com.ultramega.refinedcovers.common.render;

import com.ultramega.refinedcovers.common.cover.Cover;
import com.ultramega.refinedcovers.common.cover.CoverManager;
import com.ultramega.refinedcovers.common.cover.CoverShapes;
import com.ultramega.refinedcovers.common.cover.Covers;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.state.level.BlockBreakingRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class CoverRenderer {
    private static final Direction[] SIDES = Direction.values();

    private CoverRenderer() {
    }

    /**
     * Adds the covers to the model of a block. This is called while building a chunk mesh.
     */
    public static void collectParts(final BlockAndTintGetter level,
                                    final BlockPos pos,
                                    final BlockState state,
                                    final Consumer<BlockStateModelPart> consumer) {
        final Covers covers = CoverManager.getCovers(level, pos);
        if (covers.isEmpty()) {
            return;
        }
        final CoverGeometry.Neighbors neighbors = new LevelNeighbors(level, pos);
        for (final Direction side : SIDES) {
            final Cover cover = covers.get(side);
            if (cover == null) {
                continue;
            }
            final CoverGeometry geometry = CoverGeometry.create(
                side,
                cover,
                cover.isSolid() ? 0 : CoverShapes.getHoleBorder(state, side),
                covers,
                neighbors
            );
            consumer.accept(CoverModels.get(cover.state(), level, pos, side).getPart(geometry));
        }
    }

    /**
     * The game doesn't tell the model which block is being broken. Without that, only the core of a cable is animated.
     */
    public static void submitBreakingAnimation(final LevelRenderState renderState,
                                               final SubmitNodeCollector collector,
                                               final PoseStack poseStack) {
        final ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        final Vec3 cameraPos = renderState.cameraRenderState.pos;
        for (final BlockBreakingRenderState breaking : renderState.blockBreakingRenderStates) {
            final BlockPos pos = breaking.blockPos();
            if (CoverManager.getCovers(level, pos).isEmpty()) {
                continue;
            }
            final BlockStateModel model = createBreakingModel(level, pos, breaking.blockState());
            poseStack.pushPose();
            poseStack.translate(pos.getX() - cameraPos.x(), pos.getY() - cameraPos.y(), pos.getZ() - cameraPos.z());
            collector.submitBreakingBlockModel(poseStack, model, 0, breaking.progress());
            poseStack.popPose();
        }
    }

    /**
     * @return a model with everything that the game leaves out: the covers, the arms of a cable and the front of a device
     */
    private static BlockStateModel createBreakingModel(final BlockAndTintGetter level,
                                                       final BlockPos pos,
                                                       final BlockState state) {
        final BlockStateModelSet models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        final BlockStateModel model = models.get(state);
        final ModelAccess access = CoverModels.getAccess();
        final RandomSource random = RandomSource.createThreadLocalInstance(state.getSeed(pos));
        final List<BakedQuad> quads = new ArrayList<>(access.getQuads(model, level, pos, state, random));
        quads.removeAll(access.getQuads(model, BlockAndTintGetter.EMPTY, BlockPos.ZERO, state, random));
        final QuadCollection.Builder builder = new QuadCollection.Builder();
        quads.forEach(builder::addUnculledFace);
        return new SingleVariant(new SimpleModelWrapper(builder.build(), true, models.getParticleMaterial(state)));
    }

    private static final class LevelNeighbors implements CoverGeometry.Neighbors {
        private final BlockAndTintGetter level;
        private final BlockPos pos;
        // The covers of a neighbor can be needed multiple times, but only have to be looked up once
        private final @Nullable Covers[] covers = new @Nullable Covers[SIDES.length];

        private LevelNeighbors(final BlockAndTintGetter level, final BlockPos pos) {
            this.level = level;
            this.pos = pos;
        }

        @Override
        public BlockState getState(final Direction side) {
            return this.level.getBlockState(this.pos.relative(side));
        }

        @Override
        public Covers getCovers(final Direction side) {
            final Covers cached = this.covers[side.ordinal()];
            if (cached != null) {
                return cached;
            }
            final Covers result = CoverManager.getCovers(this.level, this.pos.relative(side));
            this.covers[side.ordinal()] = result;
            return result;
        }
    }
}

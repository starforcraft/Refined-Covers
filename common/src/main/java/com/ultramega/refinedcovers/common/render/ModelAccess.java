package com.ultramega.refinedcovers.common.render;

import com.ultramega.refinedcovers.common.cover.Covers;

import java.util.List;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

public interface ModelAccess {
    /**
     * Gets the covers in a thread-safe way: this is called while building a chunk mesh.
     */
    Covers getCovers(BlockAndTintGetter level, BlockPos pos);

    /**
     * @param level the level
     * @param pos   the position of the block that has the cover
     * @param side  the side that the cover is on
     * @param state the block that the cover looks like
     * @return the level, the way the model of the cover should see it
     */
    AbstractCoverView createView(BlockAndTintGetter level, BlockPos pos, Direction side, BlockState state);

    /**
     * @param model  the model
     * @param level  the level
     * @param pos    the position
     * @param state  the state
     * @param random the random, used to pick a variant of the model
     * @return a key that is the same if the model looks the same, or null if the model doesn't support this
     */
    @Nullable
    Object createGeometryKey(BlockStateModel model,
                             BlockAndTintGetter level,
                             BlockPos pos,
                             BlockState state,
                             RandomSource random);

    List<BakedQuad> getQuads(BlockStateModel model,
                             BlockAndTintGetter level,
                             BlockPos pos,
                             BlockState state,
                             RandomSource random);

    BakedQuad createQuad(Material.Baked material, Direction direction, List<Vector3fc> positions, long[] packedUvs);

    /**
     * Copies a quad together with its material, but uses other positions.
     */
    BakedQuad copyQuad(BakedQuad quad, List<Vector3fc> positions, long[] packedUvs, int tintIndex);

    /**
     * Wraps a model, so that it always uses the given position instead of the one it is asked for.
     */
    BlockStateModel withContext(BlockStateModel model, BlockAndTintGetter level, BlockPos pos, BlockState state);
}

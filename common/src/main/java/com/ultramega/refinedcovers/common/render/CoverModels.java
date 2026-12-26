package com.ultramega.refinedcovers.common.render;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import static com.refinedmods.refinedstorage.common.util.IdentifierUtil.createIdentifier;
import static java.util.Objects.requireNonNull;

/**
 * Remembers the models of all covers until the resources are reloaded. Can be used from any thread.
 */
public final class CoverModels {
    private static final long DEFAULT_SEED = 42L;

    @Nullable
    private static ModelAccess access;
    @Nullable
    private static volatile Cache cache;

    private CoverModels() {
    }

    public static void setAccess(final ModelAccess newAccess) {
        access = newAccess;
    }

    static ModelAccess getAccess() {
        return requireNonNull(access);
    }

    /**
     * @param state the block that the cover looks like
     * @return the model of a cover that isn't in a level
     */
    static CoverModel get(final BlockState state) {
        return getCache().get(state, BlockAndTintGetter.EMPTY, BlockPos.ZERO, DEFAULT_SEED);
    }

    /**
     * @param state the block that the cover looks like
     * @param level the level
     * @param pos   the position of the block that has the cover
     * @param side  the side that the cover is on
     * @return the model of a cover in the level, which can be connected to what is next to it
     */
    static CoverModel get(final BlockState state,
                          final BlockAndTintGetter level,
                          final BlockPos pos,
                          final Direction side) {
        return getCache().get(state, getAccess().createView(level, pos, side, state), pos, state.getSeed(pos));
    }

    private static Cache getCache() {
        final BlockStateModelSet models = Minecraft.getInstance().getModelManager().getBlockStateModelSet();
        Cache current = cache;
        if (current == null || current.models != models) {
            current = new Cache(models, getAccess());
            cache = current;
        }
        return current;
    }

    private static final class Cache {
        // A model can depend on anything that is around it, or even on its position
        private static final int MAX_SIZE = 2048;

        private final BlockStateModelSet models;
        private final ModelAccess access;
        private final Map<Direction, List<FaceQuad>> holderFaces;
        private final Map<Key, CoverModel> coverModels = new ConcurrentHashMap<>();

        private Cache(final BlockStateModelSet models, final ModelAccess access) {
            this.models = models;
            this.access = access;
            this.holderFaces = CoverModel.createFullFaces(access, new Material.Baked(
                Minecraft.getInstance()
                    .getAtlasManager()
                    .getAtlasOrThrow(AtlasIds.BLOCKS)
                    .getSprite(createIdentifier("block/cable/part_border")),
                false
            ));
        }

        private CoverModel get(final BlockState state,
                               final BlockAndTintGetter level,
                               final BlockPos pos,
                               final long seed) {
            final BlockStateModel model = this.models.get(state);
            Object geometryKey = this.access.createGeometryKey(model, level, pos, state, createRandom(seed));
            if (geometryKey == null) {
                // The model can't tell what it depends on, so the only way to find out is to compare the quads
                geometryKey = this.access.getQuads(model, level, pos, state, createRandom(seed));
            }
            final Key key = new Key(
                model,
                geometryKey,
                state.isSolidRender(),
                ModelBlockRenderer.forceOpaque(Minecraft.getInstance().options.cutoutLeaves().get(), state)
            );
            final CoverModel coverModel = this.coverModels.get(key);
            return coverModel == null ? this.create(key, state, level, pos, seed) : coverModel;
        }

        private CoverModel create(final Key key,
                                  final BlockState state,
                                  final BlockAndTintGetter level,
                                  final BlockPos pos,
                                  final long seed) {
            final CoverModel unconnected = level == BlockAndTintGetter.EMPTY
                ? null
                : this.get(state, BlockAndTintGetter.EMPTY, BlockPos.ZERO, seed);
            // Most models don't look any different in a level, so there is a model for this key now
            final CoverModel existingCoverModel = this.coverModels.get(key);
            if (existingCoverModel != null) {
                return existingCoverModel;
            }
            if (this.coverModels.size() >= MAX_SIZE) {
                this.coverModels.clear();
            }
            final CoverModel coverModel = new CoverModel(
                this.access,
                this.access.getQuads(key.model(), level, pos, state, createRandom(seed)),
                this.models.getParticleMaterial(state),
                this.holderFaces,
                key.opaque(),
                unconnected
            );
            this.coverModels.put(key, coverModel);
            return coverModel;
        }

        private static RandomSource createRandom(final long seed) {
            return RandomSource.createThreadLocalInstance(seed);
        }
    }

    private record Key(BlockStateModel model, Object geometryKey, boolean opaque, boolean forceOpaque) {
    }
}

package com.ultramega.refinedcovers.common.render;

import com.ultramega.refinedcovers.common.cover.CoverShapes;
import com.ultramega.refinedcovers.common.cover.CoverType;
import com.ultramega.refinedcovers.common.item.CoverItem;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.joml.Matrix4fc;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * Shows a single cover that looks like the block that is stored on the item.
 */
public final class CoverItemModel implements ItemModel {
    private final CoverGeometry geometry;
    private final ModelRenderProperties properties;
    private final Matrix4fc transformation;
    // The item models are baked again when the resources are reloaded, so this never has to be cleared
    private final Map<Block, BlockModel> models = new ConcurrentHashMap<>();

    private CoverItemModel(final CoverType type,
                           final ModelRenderProperties properties,
                           final Matrix4fc transformation) {
        this.geometry = CoverGeometry.createDefault(
            Direction.NORTH,
            type == CoverType.HOLLOW ? CoverShapes.CABLE_HOLE_BORDER : 0
        );
        this.properties = properties;
        this.transformation = transformation;
    }

    @Override
    public void update(final ItemStackRenderState output,
                       final ItemStack item,
                       final ItemModelResolver resolver,
                       final ItemDisplayContext displayContext,
                       @Nullable final ClientLevel level,
                       @Nullable final ItemOwner owner,
                       final int seed) {
        final Block block = CoverItem.getBlock(item);
        final BlockModel model = this.models.computeIfAbsent(block, this::createModel);
        output.appendModelIdentityElement(model);
        final ItemStackRenderState.LayerRenderState layer = output.newLayer();
        if (item.hasFoil()) {
            layer.setFoilType(ItemStackRenderState.FoilType.STANDARD);
            output.appendModelIdentityElement(ItemStackRenderState.FoilType.STANDARD);
            output.setAnimated();
        }
        for (final BlockTintSource source : CoverTints.getSources(block.defaultBlockState())) {
            layer.tintLayers().add(source.color(block.defaultBlockState()));
        }
        this.properties.applyToLayer(layer, displayContext);
        layer.setLocalTransform(this.transformation);
        layer.setExtents(model.extents);
        layer.setParticleMaterial(model.coverModel.getParticleMaterial());
        layer.prepareQuadList().addAll(model.quads.getAll());
        if (model.quads.hasMaterialFlag(BakedQuad.FLAG_ANIMATED)) {
            output.setAnimated();
        }
    }

    private BlockModel createModel(final Block block) {
        final CoverModel coverModel = CoverModels.get(block.defaultBlockState());
        final QuadCollection quads = coverModel.createQuads(this.geometry, 0);
        return new BlockModel(
            coverModel,
            quads,
            Suppliers.memoize(() -> CuboidItemModelWrapper.computeExtents(quads.getAll()))
        );
    }

    // Used as a model identity element, so this can't be a record: comparing all the quads would be slow
    @SuppressWarnings("ClassCanBeRecord")
    private static final class BlockModel {
        private final CoverModel coverModel;
        private final QuadCollection quads;
        private final Supplier<Vector3fc[]> extents;

        private BlockModel(final CoverModel coverModel,
                           final QuadCollection quads,
                           final Supplier<Vector3fc[]> extents) {
            this.coverModel = coverModel;
            this.quads = quads;
            this.extents = extents;
        }
    }

    public record Unbaked(Identifier base, CoverType coverType) implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Identifier.CODEC.fieldOf("base").forGetter(Unbaked::base),
            CoverType.CODEC.fieldOf("cover_type").forGetter(Unbaked::coverType)
        ).apply(instance, Unbaked::new));

        @Override
        public MapCodec<? extends ItemModel.Unbaked> type() {
            return CODEC;
        }

        @Override
        public ItemModel bake(final ItemModel.BakingContext context, final Matrix4fc bakingTransformation) {
            final ResolvedModel model = context.blockModelBaker().getModel(this.base);
            return new CoverItemModel(
                this.coverType,
                ModelRenderProperties.fromResolvedModel(
                    context.blockModelBaker(),
                    model,
                    model.getTopTextureSlots()
                ),
                bakingTransformation
            );
        }

        @Override
        public void resolveDependencies(final Resolver resolver) {
            resolver.markDependency(this.base);
        }
    }
}

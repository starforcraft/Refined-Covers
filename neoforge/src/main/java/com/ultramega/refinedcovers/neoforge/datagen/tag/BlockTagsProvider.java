package com.ultramega.refinedcovers.neoforge.datagen.tag;

import com.ultramega.refinedcovers.common.registry.Tags;

import com.refinedmods.refinedstorage.common.content.BlockColorMap;
import com.refinedmods.refinedstorage.common.content.Blocks;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import com.ultramega.cabletiers.common.CableTiers;
import com.ultramega.cabletiers.common.CableType;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.world.level.block.Block;

import static com.ultramega.refinedcovers.common.RefinedCovers.MOD_ID;

public final class BlockTagsProvider extends IntrinsicHolderTagsProvider<Block> {
    private static final List<BlockColorMap<?, ?>> COVERABLE_BLOCKS = List.of(
        Blocks.INSTANCE.getCable(),
        Blocks.INSTANCE.getImporter(),
        Blocks.INSTANCE.getExporter(),
        Blocks.INSTANCE.getExternalStorage(),
        Blocks.INSTANCE.getConstructor(),
        Blocks.INSTANCE.getDestructor()
    );
    private static final List<CableType> COVERABLE_CABLE_TIERS_TYPES = List.of(
        CableType.IMPORTER,
        CableType.EXPORTER,
        CableType.CONSTRUCTOR,
        CableType.DESTRUCTOR
    );

    @SuppressWarnings("deprecation")
    public BlockTagsProvider(final PackOutput output, final CompletableFuture<HolderLookup.Provider> registries) {
        super(output, Registries.BLOCK, registries, block -> block.builtInRegistryHolder().key(), MOD_ID);
    }

    @Override
    protected void addTags(final HolderLookup.Provider registries) {
        for (final BlockColorMap<?, ?> blocks : COVERABLE_BLOCKS) {
            this.tag(Tags.COVERABLE).addAll(blocks.values().stream().map(Block.class::cast));
        }
        for (final CableTiers tier : CableTiers.values()) {
            for (final CableType type : COVERABLE_CABLE_TIERS_TYPES) {
                this.tag(Tags.COVERABLE).addOptionalTag(tier.getBlockTag(type));
            }
        }
        this.tag(Tags.NOT_USABLE_AS_COVER);
    }
}

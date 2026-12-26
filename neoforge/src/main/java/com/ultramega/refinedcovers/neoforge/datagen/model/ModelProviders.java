package com.ultramega.refinedcovers.neoforge.datagen.model;

import com.ultramega.refinedcovers.common.cover.CoverType;
import com.ultramega.refinedcovers.common.registry.Items;
import com.ultramega.refinedcovers.common.render.CoverItemModel;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

import static com.ultramega.refinedcovers.common.RefinedCovers.MOD_ID;
import static com.ultramega.refinedcovers.common.RefinedCovers.createRefinedCoversIdentifier;

public final class ModelProviders extends ModelProvider {
    private static final Identifier BASE_MODEL = createRefinedCoversIdentifier("item/cover_base");

    public ModelProviders(final PackOutput output) {
        super(output, MOD_ID);
    }

    @Override
    protected void registerModels(final BlockModelGenerators blockModels, final ItemModelGenerators itemModels) {
        for (final CoverType type : CoverType.values()) {
            itemModels.itemModelOutput.accept(
                Items.INSTANCE.getCover(type),
                new CoverItemModel.Unbaked(BASE_MODEL, type)
            );
        }
    }
}

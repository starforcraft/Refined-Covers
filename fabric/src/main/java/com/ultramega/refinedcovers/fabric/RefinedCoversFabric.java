package com.ultramega.refinedcovers.fabric;

import com.ultramega.refinedcovers.common.RefinedCovers;
import com.ultramega.refinedcovers.common.cover.CoverAttachmentType;
import com.ultramega.refinedcovers.common.cover.Covers;
import com.ultramega.refinedcovers.common.registry.CreativeModeTabItems;
import com.ultramega.refinedcovers.common.registry.DataComponents;
import com.ultramega.refinedcovers.common.registry.Items;
import com.ultramega.refinedcovers.common.registry.RecipeSerializers;

import com.refinedmods.refinedstorage.common.api.RefinedStorageApi;
import com.refinedmods.refinedstorage.common.content.DirectRegistryCallback;
import com.refinedmods.refinedstorage.fabric.api.RefinedStoragePlugin;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.recipe.v1.sync.RecipeSynchronization;
import net.minecraft.core.registries.BuiltInRegistries;

public final class RefinedCoversFabric implements RefinedStoragePlugin {
    @Override
    public void onApiAvailable(final RefinedStorageApi api) {
        DataComponents.INSTANCE.register(new DirectRegistryCallback<>(BuiltInRegistries.DATA_COMPONENT_TYPE));
        Items.INSTANCE.register(new DirectRegistryCallback<>(BuiltInRegistries.ITEM));
        RecipeSerializers.INSTANCE.register(new DirectRegistryCallback<>(BuiltInRegistries.RECIPE_SERIALIZER));
        RecipeSynchronization.synchronizeRecipeSerializer(RecipeSerializers.INSTANCE.getCover());
        RecipeSynchronization.synchronizeRecipeSerializer(RecipeSerializers.INSTANCE.getHollowCover());
        api.getCableAttachmentTypeRegistry().register(Covers.ID, CoverAttachmentType.INSTANCE);
        CreativeModeTabEvents.modifyOutputEvent(RefinedCovers.creativeTab())
            .register(entries -> CreativeModeTabItems.append(entries::accept));
    }
}

package com.ultramega.refinedcovers.common.compat.jei;

import com.ultramega.refinedcovers.common.recipe.CoverRecipe;
import com.ultramega.refinedcovers.common.recipe.HollowCoverRecipe;
import com.ultramega.refinedcovers.common.registry.DataComponents;
import com.ultramega.refinedcovers.common.registry.Items;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.IExtendableCraftingRecipeCategory;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import net.minecraft.resources.Identifier;

import static com.ultramega.refinedcovers.common.RefinedCovers.createRefinedCoversIdentifier;

@JeiPlugin
public class RefinedCoversJeiPlugin implements IModPlugin {
    private static final Identifier ID = createRefinedCoversIdentifier("plugin");

    @Override
    public Identifier getPluginUid() {
        return ID;
    }

    @Override
    public void registerItemSubtypes(final ISubtypeRegistration registration) {
        registration.registerFromDataComponentTypes(
            Items.INSTANCE.getCover(),
            DataComponents.INSTANCE.getCoverBlock()
        );
        registration.registerFromDataComponentTypes(
            Items.INSTANCE.getHollowCover(),
            DataComponents.INSTANCE.getCoverBlock()
        );
    }

    @Override
    public void registerVanillaCategoryExtensions(final IVanillaCategoryExtensionRegistration registration) {
        final IExtendableCraftingRecipeCategory category = registration.getCraftingCategory();
        category.addExtension(CoverRecipe.class, new CoverRecipeExtension());
        category.addExtension(HollowCoverRecipe.class, new HollowCoverRecipeExtension());
    }
}

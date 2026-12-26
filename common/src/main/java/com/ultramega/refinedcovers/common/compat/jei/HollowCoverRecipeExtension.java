package com.ultramega.refinedcovers.common.compat.jei;

import com.ultramega.refinedcovers.common.recipe.HollowCoverRecipe;
import com.ultramega.refinedcovers.common.registry.Items;

import java.util.List;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.SlotDisplay;

class HollowCoverRecipeExtension extends AbstractCoverRecipeExtension<HollowCoverRecipe> {
    @Override
    public void setRecipe(final RecipeHolder<HollowCoverRecipe> recipe,
                          final IRecipeLayoutBuilder builder,
                          final ICraftingGridHelper craftingGridHelper,
                          final IFocusGroup focuses) {
        this.setBlocks(builder, craftingGridHelper, Items.INSTANCE.getCover()::createStack, Items.INSTANCE.getHollowCover()::createStack);
    }

    @Override
    public List<SlotDisplay> getIngredients(final RecipeHolder<HollowCoverRecipe> recipe) {
        return List.of(this.createDisplay(Items.INSTANCE.getCover()::createStack));
    }
}

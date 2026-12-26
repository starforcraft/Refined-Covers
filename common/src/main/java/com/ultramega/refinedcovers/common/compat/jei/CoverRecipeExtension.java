package com.ultramega.refinedcovers.common.compat.jei;

import com.ultramega.refinedcovers.common.recipe.CoverRecipe;

import java.util.List;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.recipe.IFocusGroup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.SlotDisplay;

class CoverRecipeExtension extends AbstractCoverRecipeExtension<CoverRecipe> {
    private static final int INGREDIENT_SLOT = 3;

    @Override
    public void setRecipe(final RecipeHolder<CoverRecipe> recipe,
                          final IRecipeLayoutBuilder builder,
                          final ICraftingGridHelper craftingGridHelper,
                          final IFocusGroup focuses) {
        this.setBlocks(builder, craftingGridHelper, ItemStack::new, recipe.value()::createResult)
            .get(INGREDIENT_SLOT)
            .add(recipe.value().getIngredient());
    }

    @Override
    public List<SlotDisplay> getIngredients(final RecipeHolder<CoverRecipe> recipe) {
        return List.of(recipe.value().getIngredient().display(), this.createDisplay(ItemStack::new));
    }
}

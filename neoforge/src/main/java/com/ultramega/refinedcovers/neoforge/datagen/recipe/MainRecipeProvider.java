package com.ultramega.refinedcovers.neoforge.datagen.recipe;

import com.ultramega.refinedcovers.common.recipe.CoverRecipe;
import com.ultramega.refinedcovers.common.recipe.HollowCoverRecipe;

import java.util.concurrent.CompletableFuture;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.Tags;

import static com.ultramega.refinedcovers.common.RefinedCovers.createRefinedCoversIdentifier;

public final class MainRecipeProvider extends RecipeProvider {
    private static final int COVERS_PER_BLOCK = 6;

    private MainRecipeProvider(final HolderLookup.Provider registries, final RecipeOutput output) {
        super(registries, output);
    }

    @Override
    protected void buildRecipes() {
        this.output.accept(
            createKey("cover"),
            new CoverRecipe(this.tag(Tags.Items.NUGGETS_IRON), COVERS_PER_BLOCK),
            null
        );
        this.output.accept(createKey("hollow_cover"), HollowCoverRecipe.INSTANCE, null);
    }

    private static ResourceKey<Recipe<?>> createKey(final String id) {
        return ResourceKey.create(Registries.RECIPE, createRefinedCoversIdentifier(id));
    }

    public static final class Runner extends RecipeProvider.Runner {
        public Runner(final PackOutput packOutput, final CompletableFuture<HolderLookup.Provider> registries) {
            super(packOutput, registries);
        }

        @Override
        protected RecipeProvider createRecipeProvider(final HolderLookup.Provider registries,
                                                      final RecipeOutput output) {
            return new MainRecipeProvider(registries, output);
        }

        @Override
        public String getName() {
            return "Refined Covers recipes";
        }
    }
}

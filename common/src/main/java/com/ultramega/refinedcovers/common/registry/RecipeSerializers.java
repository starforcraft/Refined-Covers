package com.ultramega.refinedcovers.common.registry;

import com.ultramega.refinedcovers.common.recipe.CoverRecipe;
import com.ultramega.refinedcovers.common.recipe.HollowCoverRecipe;

import com.refinedmods.refinedstorage.common.content.RegistryCallback;

import java.util.function.Supplier;

import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jspecify.annotations.Nullable;

import static java.util.Objects.requireNonNull;

public final class RecipeSerializers {
    public static final RecipeSerializers INSTANCE = new RecipeSerializers();

    @Nullable
    private Supplier<RecipeSerializer<CoverRecipe>> cover;
    @Nullable
    private Supplier<RecipeSerializer<HollowCoverRecipe>> hollowCover;

    private RecipeSerializers() {
    }

    public void register(final RegistryCallback<RecipeSerializer<?>> callback) {
        this.cover = callback.register(
            ContentIds.COVER,
            () -> new RecipeSerializer<>(CoverRecipe.CODEC, CoverRecipe.STREAM_CODEC)
        );
        this.hollowCover = callback.register(
            ContentIds.HOLLOW_COVER,
            () -> new RecipeSerializer<>(HollowCoverRecipe.CODEC, HollowCoverRecipe.STREAM_CODEC)
        );
    }

    public RecipeSerializer<CoverRecipe> getCover() {
        return requireNonNull(this.cover).get();
    }

    public RecipeSerializer<HollowCoverRecipe> getHollowCover() {
        return requireNonNull(this.hollowCover).get();
    }
}

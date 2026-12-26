package com.ultramega.refinedcovers.common.recipe;

import com.ultramega.refinedcovers.common.cover.CoverBlocks;
import com.ultramega.refinedcovers.common.registry.Items;
import com.ultramega.refinedcovers.common.registry.RecipeSerializers;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

public class CoverRecipe extends CustomRecipe {
    public static final MapCodec<CoverRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Ingredient.CODEC.fieldOf("ingredient").forGetter(CoverRecipe::getIngredient),
        ExtraCodecs.intRange(1, 64).fieldOf("count").forGetter(CoverRecipe::getCount)
    ).apply(instance, CoverRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CoverRecipe> STREAM_CODEC = StreamCodec.composite(
        Ingredient.CONTENTS_STREAM_CODEC, CoverRecipe::getIngredient,
        ByteBufCodecs.VAR_INT, CoverRecipe::getCount,
        CoverRecipe::new
    );

    private static final int INGREDIENTS = 2;

    private final Ingredient ingredient;
    private final int count;

    public CoverRecipe(final Ingredient ingredient, final int count) {
        this.ingredient = ingredient;
        this.count = count;
    }

    public Ingredient getIngredient() {
        return this.ingredient;
    }

    public int getCount() {
        return this.count;
    }

    @Override
    public boolean matches(final CraftingInput input, final Level level) {
        return this.findBlock(input) != null;
    }

    @Override
    public ItemStack assemble(final CraftingInput input) {
        final Block block = this.findBlock(input);
        return block == null ? ItemStack.EMPTY : this.createResult(block);
    }

    public ItemStack createResult(final Block block) {
        return Items.INSTANCE.getCover().createStack(block, this.count);
    }

    @Nullable
    private Block findBlock(final CraftingInput input) {
        if (input.ingredientCount() != INGREDIENTS) {
            return null;
        }
        Block block = null;
        boolean ingredientFound = false;
        for (int i = 0; i < input.size(); ++i) {
            final ItemStack stack = input.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (!ingredientFound && this.ingredient.test(stack)) {
                ingredientFound = true;
                continue;
            }
            block = CoverBlocks.getFromStack(stack);
            if (block == null) {
                return null;
            }
        }
        return ingredientFound ? block : null;
    }

    @Override
    public RecipeSerializer<CoverRecipe> getSerializer() {
        return RecipeSerializers.INSTANCE.getCover();
    }
}

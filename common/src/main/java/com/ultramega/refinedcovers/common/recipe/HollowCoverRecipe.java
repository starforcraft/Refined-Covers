package com.ultramega.refinedcovers.common.recipe;

import com.ultramega.refinedcovers.common.item.CoverItem;
import com.ultramega.refinedcovers.common.registry.Items;
import com.ultramega.refinedcovers.common.registry.RecipeSerializers;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class HollowCoverRecipe extends CustomRecipe {
    public static final HollowCoverRecipe INSTANCE = new HollowCoverRecipe();
    public static final MapCodec<HollowCoverRecipe> CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, HollowCoverRecipe> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    private HollowCoverRecipe() {
    }

    @Override
    public boolean matches(final CraftingInput input, final Level level) {
        return !this.findCover(input).isEmpty();
    }

    @Override
    public ItemStack assemble(final CraftingInput input) {
        final ItemStack cover = this.findCover(input);
        return cover.isEmpty() ? ItemStack.EMPTY : this.createResult(cover);
    }

    public ItemStack createResult(final ItemStack cover) {
        return Items.INSTANCE.getHollowCover().createStack(CoverItem.getBlock(cover));
    }

    private ItemStack findCover(final CraftingInput input) {
        if (input.ingredientCount() != 1) {
            return ItemStack.EMPTY;
        }
        for (int i = 0; i < input.size(); ++i) {
            final ItemStack stack = input.getItem(i);
            if (stack.is(Items.INSTANCE.getCover())) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public RecipeSerializer<HollowCoverRecipe> getSerializer() {
        return RecipeSerializers.INSTANCE.getHollowCover();
    }
}

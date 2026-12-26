package com.ultramega.refinedcovers.common.compat.jei;

import com.ultramega.refinedcovers.common.cover.CoverBlocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

import com.google.common.base.Suppliers;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.ICraftingCategoryExtension;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

/**
 * Shows a recipe that exists for every block that can be turned into a cover.
 */
abstract class AbstractCoverRecipeExtension<R extends CraftingRecipe> implements ICraftingCategoryExtension<R> {
    private static final int GRID_SIZE = 3;
    private static final int MIDDLE_SLOT = 4;

    // JEI is started again when the tags are reloaded, so this doesn't have to be cleared
    private final Supplier<List<Block>> blocks = Suppliers.memoize(() -> BuiltInRegistries.ITEM.stream()
        .<@Nullable Block>map(item -> CoverBlocks.getFromStack(item.getDefaultInstance()))
        .filter(Objects::nonNull)
        .toList());

    /**
     * Shows the input and output for every block, so that the output always belongs to the input that is shown.
     */
    protected List<IRecipeSlotBuilder> setBlocks(final IRecipeLayoutBuilder builder,
                                                 final ICraftingGridHelper craftingGridHelper,
                                                 final Function<Block, ItemStack> input,
                                                 final Function<Block, ItemStack> output) {
        final List<@Nullable List<@Nullable ItemStack>> inputs = new ArrayList<>(Collections.nCopies(GRID_SIZE * GRID_SIZE, null));
        inputs.set(MIDDLE_SLOT, this.createStacks(input));
        final List<IRecipeSlotBuilder> slots = craftingGridHelper.createAndSetInputs(builder, inputs, GRID_SIZE, GRID_SIZE);
        builder.setShapeless();
        builder.createFocusLink(slots.get(MIDDLE_SLOT), craftingGridHelper.createAndSetOutputs(builder, this.createStacks(output)));
        return slots;
    }

    private List<@Nullable ItemStack> createStacks(final Function<Block, ItemStack> factory) {
        return new ArrayList<>(this.blocks.get().stream().map(factory).toList());
    }

    protected SlotDisplay createDisplay(final Function<Block, ItemStack> factory) {
        return new SlotDisplay.Composite(this.blocks.get()
            .stream()
            .map(factory)
            .<SlotDisplay>map(stack -> new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(stack)))
            .toList());
    }
}

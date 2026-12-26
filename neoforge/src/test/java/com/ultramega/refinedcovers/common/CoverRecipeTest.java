package com.ultramega.refinedcovers.common;

import com.ultramega.refinedcovers.common.registry.Items;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import static net.minecraft.world.item.Items.BEDROCK;
import static net.minecraft.world.item.Items.CHEST;
import static net.minecraft.world.item.Items.GLASS;
import static net.minecraft.world.item.Items.GOLD_NUGGET;
import static net.minecraft.world.item.Items.GRASS_BLOCK;
import static net.minecraft.world.item.Items.IRON_NUGGET;
import static net.minecraft.world.item.Items.OAK_LEAVES;
import static net.minecraft.world.item.Items.OAK_LOG;
import static net.minecraft.world.item.Items.STICK;
import static net.minecraft.world.item.Items.STONE;
import static net.minecraft.world.item.Items.STONE_SLAB;

public final class CoverRecipeTest {
    private CoverRecipeTest() {
    }

    @MinecraftIntegrationTest
    public static void shouldCraftCovers(final GameTestHelper helper) {
        final List<Block> blocks = List.of(
            Blocks.STONE, Blocks.OAK_LOG, Blocks.GLASS, Blocks.GRASS_BLOCK, Blocks.OAK_LEAVES, Blocks.BEDROCK);
        final List<net.minecraft.world.item.Item> items = List.of(
            STONE, OAK_LOG, GLASS, GRASS_BLOCK, OAK_LEAVES, BEDROCK);
        for (int i = 0; i < blocks.size(); ++i) {
            final ItemStack expected = Items.INSTANCE.getCover().createStack(blocks.get(i), 6);
            final ItemStack block = new ItemStack(items.get(i));
            assertCrafted(helper, expected, block, new ItemStack(IRON_NUGGET));
            // The order doesn't matter
            assertCrafted(helper, expected, new ItemStack(IRON_NUGGET), block);
            assertCrafted(helper, expected, new ItemStack(IRON_NUGGET), ItemStack.EMPTY, ItemStack.EMPTY, block);
        }
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void shouldNotCraftCoversWithWrongIngredients(final GameTestHelper helper) {
        final ItemStack nugget = new ItemStack(IRON_NUGGET);
        final ItemStack bedrock = new ItemStack(BEDROCK);
        assertCrafted(helper, ItemStack.EMPTY, nugget);
        assertCrafted(helper, ItemStack.EMPTY, bedrock);
        assertCrafted(helper, ItemStack.EMPTY, nugget, nugget);
        assertCrafted(helper, ItemStack.EMPTY, bedrock, bedrock);
        assertCrafted(helper, ItemStack.EMPTY, bedrock, new ItemStack(GOLD_NUGGET));
        assertCrafted(helper, ItemStack.EMPTY, bedrock, nugget, nugget);
        assertCrafted(helper, ItemStack.EMPTY, bedrock, bedrock, nugget);
        assertCrafted(helper, ItemStack.EMPTY, bedrock, nugget, new ItemStack(STICK));
        assertCrafted(helper, ItemStack.EMPTY, new ItemStack(CHEST), nugget);
        assertCrafted(helper, ItemStack.EMPTY, new ItemStack(STONE_SLAB), nugget);
        assertCrafted(helper, ItemStack.EMPTY, new ItemStack(STICK), nugget);
        helper.succeed();
    }

    @MinecraftIntegrationTest
    public static void shouldCraftHollowCover(final GameTestHelper helper) {
        final ItemStack cover = Items.INSTANCE.getCover().createStack(Blocks.OAK_LOG, 3);
        final ItemStack hollowCover = Items.INSTANCE.getHollowCover().createStack(Blocks.OAK_LOG);
        assertCrafted(helper, hollowCover, cover);
        assertCrafted(helper, ItemStack.EMPTY, cover, cover);
        assertCrafted(helper, ItemStack.EMPTY, hollowCover);
        helper.succeed();
    }

    private static void assertCrafted(final GameTestHelper helper,
                                      final ItemStack expected,
                                      final ItemStack... ingredients) {
        final List<ItemStack> grid = new ArrayList<>(Arrays.asList(ingredients));
        while (grid.size() < 4) {
            grid.add(ItemStack.EMPTY);
        }
        final CraftingInput input = CraftingInput.of(2, 2, grid);
        final ItemStack result = helper.getLevel()
            .recipeAccess()
            .getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
            .map(recipe -> recipe.value().assemble(input))
            .orElse(ItemStack.EMPTY);
        helper.assertTrue(
            ItemStack.matches(result, expected),
            "Crafting " + Arrays.toString(ingredients) + " should give " + expected + ", but got " + result
        );
    }
}

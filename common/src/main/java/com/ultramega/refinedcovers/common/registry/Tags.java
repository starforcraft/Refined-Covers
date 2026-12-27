package com.ultramega.refinedcovers.common.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import static com.ultramega.refinedcovers.common.RefinedCovers.createRefinedCoversIdentifier;

public final class Tags {
    public static final TagKey<Block> COVERABLE = createBlockTag("coverable");
    public static final TagKey<Block> NOT_USABLE_AS_COVER = createBlockTag("not_usable_as_cover");
    public static final TagKey<Item> WRENCH = TagKey.create(
        Registries.ITEM,
        Identifier.fromNamespaceAndPath("c", "tools/wrench")
    );

    private Tags() {
    }

    private static TagKey<Block> createBlockTag(final String id) {
        return TagKey.create(Registries.BLOCK, createRefinedCoversIdentifier(id));
    }
}
